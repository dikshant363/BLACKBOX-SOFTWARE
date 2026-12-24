#include <stdio.h>
#include <string.h>
#include <unistd.h>

#include "freertos/FreeRTOS.h"
#include "freertos/task.h"
#include "driver/gpio.h"
#include "driver/i2s_pdm.h"
#include "driver/spi_common.h"
#include "esp_adc/adc_oneshot.h"
#include "esp_adc/adc_cali.h"
#include "esp_adc/adc_cali_scheme.h"
#include "esp_log.h"
#include "esp_vfs_fat.h"
#include "sdmmc_cmd.h"

#include "battery_math.h"
#include "ble_protocol.h"
#include "board_config.h"
#include "recorder_sm.h"
#include "wav_format.h"

static const char *TAG = "BLACKBOX";

static bb_recorder_t g_rec;
static i2s_chan_handle_t g_rx_chan = NULL;
static sdmmc_card_t *g_card = NULL;
static adc_oneshot_unit_handle_t g_adc = NULL;
static adc_cali_handle_t g_adc_cali = NULL;

static FILE *g_wav_fp = NULL;
static uint32_t g_wav_data_bytes = 0U;
static uint32_t g_session_idx = 0U;
static bool g_low_bat = false;

static void init_ui_gpio(void) {
    gpio_config_t led_cfg = {
        .pin_bit_mask = 1ULL << BB_PIN_LED_GREEN,
        .mode = GPIO_MODE_OUTPUT,
        .pull_up_en = GPIO_PULLUP_DISABLE,
        .pull_down_en = GPIO_PULLDOWN_DISABLE,
        .intr_type = GPIO_INTR_DISABLE,
    };
    gpio_config(&led_cfg);
    gpio_set_level(BB_PIN_LED_GREEN, 0);

    gpio_config_t btn_cfg = {
        .pin_bit_mask = 1ULL << BB_PIN_BTN_REC,
        .mode = GPIO_MODE_INPUT,
        .pull_up_en = GPIO_PULLUP_ENABLE,
        .pull_down_en = GPIO_PULLDOWN_DISABLE,
        .intr_type = GPIO_INTR_DISABLE,
    };
    gpio_config(&btn_cfg);
}

static esp_err_t init_battery_adc(void) {
    adc_oneshot_unit_init_cfg_t unit_cfg = {
        .unit_id = ADC_UNIT_1,
    };
    ESP_ERROR_CHECK(adc_oneshot_new_unit(&unit_cfg, &g_adc));

    adc_oneshot_chan_cfg_t chan_cfg = {
        .bitwidth = ADC_BITWIDTH_DEFAULT,
        .atten = ADC_ATTEN_DB_12,
    };
    ESP_ERROR_CHECK(adc_oneshot_config_channel(g_adc, ADC_CHANNEL_0, &chan_cfg)); /* GPIO 1 */

#if ADC_CALI_SCHEME_CURVE_FITTING_SUPPORTED
    adc_cali_curve_fitting_config_t cali_cfg = {
        .unit_id = ADC_UNIT_1,
        .chan = ADC_CHANNEL_0,
        .atten = ADC_ATTEN_DB_12,
        .bitwidth = ADC_BITWIDTH_DEFAULT,
    };
    if (adc_cali_create_scheme_curve_fitting(&cali_cfg, &g_adc_cali) != ESP_OK) {
        g_adc_cali = NULL;
    }
#endif
    return ESP_OK;
}

static uint32_t read_vbat_mv(void) {
    int raw = 0;
    if (adc_oneshot_read(g_adc, ADC_CHANNEL_0, &raw) != ESP_OK) {
        return 0U;
    }
    int adc_mv = (raw * 3300) / 4095;
    if (g_adc_cali != NULL) {
        int cal_mv = 0;
        if (adc_cali_raw_to_voltage(g_adc_cali, raw, &cal_mv) == ESP_OK) {
            adc_mv = cal_mv;
        }
    }
    return bb_battery_adc_to_mv((uint32_t)adc_mv, BB_BAT_DIVIDER_NUM, BB_BAT_DIVIDER_DEN);
}

static esp_err_t init_sdcard(void) {
    esp_vfs_fat_sdmmc_mount_config_t mount_cfg = {
        .format_if_mount_failed = false,
        .max_files = 4,
        .allocation_unit_size = 16 * 1024,
    };
    sdmmc_host_t host = SDSPI_HOST_DEFAULT();
    spi_bus_config_t bus_cfg = {
        .mosi_io_num = BB_PIN_SD_MOSI,
        .miso_io_num = BB_PIN_SD_MISO,
        .sclk_io_num = BB_PIN_SD_CLK,
        .quadwp_io_num = -1,
        .quadhd_io_num = -1,
        .max_transfer_sz = 8192,
    };
    esp_err_t err = spi_bus_initialize(host.slot, &bus_cfg, SDSPI_DEFAULT_DMA);
    if (err != ESP_OK) {
        return err;
    }
    sdspi_device_config_t slot_cfg = SDSPI_DEVICE_CONFIG_DEFAULT();
    slot_cfg.gpio_cs = BB_PIN_SD_CS;
    slot_cfg.host_id = host.slot;
    return esp_vfs_fat_sdspi_mount(BB_SD_MOUNT_POINT, &host, &slot_cfg, &mount_cfg, &g_card);
}

static esp_err_t init_pdm_stereo_mics(void) {
    i2s_chan_config_t chan_cfg = I2S_CHANNEL_DEFAULT_CONFIG(I2S_NUM_0, I2S_ROLE_MASTER);
    ESP_ERROR_CHECK(i2s_new_channel(&chan_cfg, NULL, &g_rx_chan));

    i2s_pdm_rx_config_t pdm_cfg = {
        .clk_cfg = I2S_PDM_RX_CLK_DEFAULT_CONFIG(BB_AUDIO_SAMPLE_HZ),
        .slot_cfg = I2S_PDM_RX_SLOT_DEFAULT_CONFIG(I2S_DATA_BIT_WIDTH_16BIT, I2S_SLOT_MODE_STEREO),
        .gpio_cfg = {
            .clk = BB_PIN_PDM_CLK,
            .din = BB_PIN_PDM_DATA,
            .invert_flags = { .clk_inv = false },
        },
    };
    esp_err_t err = i2s_channel_init_pdm_rx_mode(g_rx_chan, &pdm_cfg);
    if (err != ESP_OK) {
        return err;
    }
    return i2s_channel_enable(g_rx_chan);
}

static void sync_wav_header(void) {
    if (!g_wav_fp) {
        return;
    }
    uint8_t hdr[BB_WAV_HEADER_BYTES];
    bb_wav_write_header(hdr, BB_AUDIO_SAMPLE_HZ, BB_AUDIO_CHANNELS, BB_AUDIO_BITS, g_wav_data_bytes);
    fseek(g_wav_fp, 0, SEEK_SET);
    fwrite(hdr, 1, sizeof(hdr), g_wav_fp);
    fseek(g_wav_fp, 0, SEEK_END);
    fflush(g_wav_fp);
    fsync(fileno(g_wav_fp));
}

static void close_recording(void) {
    if (!g_wav_fp) {
        return;
    }
    sync_wav_header();
    fclose(g_wav_fp);
    g_wav_fp = NULL;
    ESP_LOGI(TAG, "Closed WAV (%lu bytes, %lu highlights)",
             (unsigned long)g_wav_data_bytes, (unsigned long)g_rec.highlights);
}

static bool open_recording(void) {
    char path[64];
    snprintf(path, sizeof(path), BB_SD_MOUNT_POINT "/REC_%04lu.WAV", (unsigned long)(++g_session_idx));
    g_wav_fp = fopen(path, "wb");
    if (!g_wav_fp) {
        bb_recorder_step(&g_rec, BB_EVT_FAULT, BB_ERR_SD_WRITE_FAIL);
        return false;
    }
    uint8_t hdr[BB_WAV_HEADER_BYTES];
    g_wav_data_bytes = 0U;
    bb_wav_write_header(hdr, BB_AUDIO_SAMPLE_HZ, BB_AUDIO_CHANNELS, BB_AUDIO_BITS, 0U);
    fwrite(hdr, 1, sizeof(hdr), g_wav_fp);
    fflush(g_wav_fp);
    ESP_LOGI(TAG, "Recording -> %s", path);
    return true;
}

static void update_led(uint32_t tick_ms) {
    switch (g_rec.state) {
        case BB_STATE_RECORDING:
            gpio_set_level(BB_PIN_LED_GREEN, ((tick_ms / 500U) & 1U) ? 1 : 0);
            break;
        case BB_STATE_ERROR:
        case BB_STATE_LOW_BATTERY:
            gpio_set_level(BB_PIN_LED_GREEN, ((tick_ms / 120U) & 1U) ? 1 : 0);
            break;
        default:
            gpio_set_level(BB_PIN_LED_GREEN, 0);
            break;
    }
}

void app_main(void) {
    bb_recorder_init(&g_rec);
    init_ui_gpio();
    init_battery_adc();

    ESP_LOGI(TAG, "BLACKBOX %s | HW=%s | PROTO=%s", BB_FW_VERSION, BB_HW_REV, BB_PROTO_VERSION);

    if (init_sdcard() != ESP_OK) {
        ESP_LOGE(TAG, "microSD mount failed (%s)", BB_ERR_SD_MISSING);
        bb_recorder_step(&g_rec, BB_EVT_FAULT, BB_ERR_SD_MISSING);
    }
    if (g_rec.state != BB_STATE_ERROR && init_pdm_stereo_mics() != ESP_OK) {
        ESP_LOGE(TAG, "PDM mic init failed (%s)", BB_ERR_MIC_INIT_FAIL);
        bb_recorder_step(&g_rec, BB_EVT_FAULT, BB_ERR_MIC_INIT_FAIL);
    }

    uint8_t audio_buf[2048];
    bool btn_down = false;
    uint32_t btn_down_ms = 0U;
    uint32_t last_header_ms = 0U;
    uint32_t last_bat_ms = 0U;
    uint32_t now_ms = 0U;

    while (1) {
        now_ms = (uint32_t)(xTaskGetTickCount() * portTICK_PERIOD_MS);

        /* Poll battery every 2s with hysteresis */
        if (now_ms - last_bat_ms >= 2000U) {
            last_bat_ms = now_ms;
            uint32_t vbat_mv = read_vbat_mv();
            g_low_bat = bb_battery_update_low_flag(g_low_bat, vbat_mv, BB_BAT_STOP_MV, BB_BAT_RECOVER_MV);
            if (g_low_bat && g_rec.state != BB_STATE_LOW_BATTERY) {
                close_recording();
                bb_recorder_step(&g_rec, BB_EVT_LOW_BAT_TRIGGER, BB_ERR_LOW_BATTERY);
            } else if (!g_low_bat && g_rec.state == BB_STATE_LOW_BATTERY) {
                bb_recorder_step(&g_rec, BB_EVT_LOW_BAT_CLEAR, BB_ERR_OK);
            }
        }

        /* Debounced button (SW1 active LOW on GPIO 14) */
        bool pressed = (gpio_get_level(BB_PIN_BTN_REC) == 0);
        if (pressed && !btn_down) {
            btn_down = true;
            btn_down_ms = now_ms;
        } else if (!pressed && btn_down) {
            uint32_t held = now_ms - btn_down_ms;
            btn_down = false;
            if (held >= BB_BTN_LONG_MS) {
                bb_state_t prev = g_rec.state;
                bb_state_t next = bb_recorder_step(&g_rec, BB_EVT_LONG_PRESS, BB_ERR_OK);
                if (prev == BB_STATE_IDLE && next == BB_STATE_RECORDING) {
                    open_recording();
                } else if (prev == BB_STATE_RECORDING && next == BB_STATE_IDLE) {
                    close_recording();
                }
            } else if (held >= BB_BTN_DEBOUNCE_MS) {
                bb_recorder_step(&g_rec, BB_EVT_SHORT_PRESS, BB_ERR_OK);
                ESP_LOGI(TAG, "Highlight #%lu", (unsigned long)g_rec.highlights);
            }
        }

        /* Stream stereo PDM PCM audio to SD card + periodic header sync */
        if (g_rec.state == BB_STATE_RECORDING && g_wav_fp && g_rx_chan) {
            size_t bytes_read = 0;
            if (i2s_channel_read(g_rx_chan, audio_buf, sizeof(audio_buf), &bytes_read, 50) == ESP_OK && bytes_read > 0) {
                size_t wrote = fwrite(audio_buf, 1, bytes_read, g_wav_fp);
                if (wrote != bytes_read) {
                    close_recording();
                    bb_recorder_step(&g_rec, BB_EVT_FAULT, BB_ERR_SD_WRITE_FAIL);
                } else {
                    g_wav_data_bytes += (uint32_t)wrote;
                }
            }
            if (now_ms - last_header_ms >= 2000U) {
                last_header_ms = now_ms;
                sync_wav_header();
            }
        }

        update_led(now_ms);
        vTaskDelay(pdMS_TO_TICKS(10));
    }
}
