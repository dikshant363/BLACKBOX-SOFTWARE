#include <assert.h>
#include <stdio.h>
#include <string.h>

#include "../main/battery_math.h"
#include "../main/ble_protocol.h"
#include "../main/board_config.h"
#include "../main/recorder_sm.h"
#include "../main/wav_format.h"

static uint32_t read_le32(const uint8_t *p) {
    return (uint32_t)p[0] | ((uint32_t)p[1] << 8) | ((uint32_t)p[2] << 16) | ((uint32_t)p[3] << 24);
}

static uint16_t read_le16(const uint8_t *p) {
    return (uint16_t)p[0] | ((uint16_t)p[1] << 8);
}

static void test_wav_header(void) {
    uint8_t hdr[BB_WAV_HEADER_BYTES];
    bb_wav_write_header(hdr, 16000U, 2U, 16U, 64000U);
    assert(memcmp(hdr, "RIFF", 4) == 0);
    assert(read_le32(hdr + 4) == 36U + 64000U);
    assert(memcmp(hdr + 8, "WAVEfmt ", 8) == 0);
    assert(read_le16(hdr + 20) == 1U);       /* PCM */
    assert(read_le16(hdr + 22) == 2U);       /* Stereo */
    assert(read_le32(hdr + 24) == 16000U);   /* 16 kHz */
    assert(read_le32(hdr + 28) == 64000U);   /* 16000 * 2 * 2 */
    assert(read_le16(hdr + 32) == 4U);       /* Block align */
    assert(read_le16(hdr + 34) == 16U);      /* Bits */
    assert(memcmp(hdr + 36, "data", 4) == 0);
    assert(read_le32(hdr + 40) == 64000U);

    bb_wav_patch_sizes(hdr, 128000U);
    assert(read_le32(hdr + 4) == 36U + 128000U);
    assert(read_le32(hdr + 40) == 128000U);
}

static void test_battery_math(void) {
    assert(bb_battery_adc_to_mv(2100U, 2U, 1U) == 4200U);
    assert(bb_battery_adc_to_mv(1000U, 2U, 0U) == 0U);
    assert(bb_battery_mv_to_pct(3200U) == 0U);
    assert(bb_battery_mv_to_pct(3800U) == 50U);
    assert(bb_battery_mv_to_pct(4200U) == 100U);
    assert(bb_battery_mv_to_pct(4350U) == 100U);

    bool low = bb_battery_update_low_flag(false, 3500U, 3450U, 3600U);
    assert(!low);
    low = bb_battery_update_low_flag(low, 3400U, 3450U, 3600U);
    assert(low);
    low = bb_battery_update_low_flag(low, 3550U, 3450U, 3600U);
    assert(low); /* Hysteresis keeps flag latched */
    low = bb_battery_update_low_flag(low, 3600U, 3450U, 3600U);
    assert(!low);
}

static void test_recorder_sm(void) {
    bb_recorder_t r;
    bb_recorder_init(&r);
    assert(r.state == BB_STATE_IDLE);
    assert(strcmp(r.last_error, BB_ERR_OK) == 0);

    /* Short press while idle does nothing */
    bb_recorder_step(&r, BB_EVT_SHORT_PRESS, NULL);
    assert(r.highlights == 0U);

    /* Long press starts recording, short press increments highlights */
    assert(bb_recorder_step(&r, BB_EVT_LONG_PRESS, NULL) == BB_STATE_RECORDING);
    bb_recorder_step(&r, BB_EVT_SHORT_PRESS, NULL);
    bb_recorder_step(&r, BB_EVT_SHORT_PRESS, NULL);
    assert(r.highlights == 2U);

    /* Low battery interrupts recording safely */
    assert(bb_recorder_step(&r, BB_EVT_LOW_BAT_TRIGGER, NULL) == BB_STATE_LOW_BATTERY);
    assert(strcmp(r.last_error, BB_ERR_LOW_BATTERY) == 0);
    assert(bb_recorder_step(&r, BB_EVT_LOW_BAT_CLEAR, NULL) == BB_STATE_IDLE);

    /* Fault -> Recover */
    assert(bb_recorder_step(&r, BB_EVT_FAULT, BB_ERR_SD_MISSING) == BB_STATE_ERROR);
    assert(strcmp(r.last_error, BB_ERR_SD_MISSING) == 0);
    assert(bb_recorder_step(&r, BB_EVT_RECOVER, NULL) == BB_STATE_IDLE);

    /* Forbidden Octal PSRAM pins sanity check */
    assert(BB_PIN_PDM_CLK < 26 && BB_PIN_PDM_DATA < 26);
    assert(BB_PIN_SD_CS < 26 && BB_PIN_SD_MOSI < 26 && BB_PIN_SD_CLK < 26 && BB_PIN_SD_MISO < 26);
    assert(BB_PIN_BTN_REC < 26 && BB_PIN_LED_GREEN < 26 && BB_PIN_BAT_ADC == 1);
}

int main(void) {
    test_wav_header();
    test_battery_math();
    test_recorder_sm();
    printf("ALL FIRMWARE CORE UNIT TESTS PASSED\n");
    return 0;
}
