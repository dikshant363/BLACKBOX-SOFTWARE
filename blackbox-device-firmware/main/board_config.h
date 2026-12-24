#pragma once

/*
 * BLACKBOX Standard Edition — PCB v1 Hardware Pin Map
 * Source of truth: HARDWARE/STANDARD/PCB_V1_CUPRIO_SUMMARY.md
 * Cuprio Connect board: 002f4f8a-f2fc-4694-b424-150c1b830770 (rev 18, signed_off)
 * MCU: ESP32-S3-WROOM-1-N16R8 (16 MB Flash / 8 MB Octal PSRAM)
 *
 * FORBIDDEN PINS (Octal PSRAM / Flash): GPIO 26..37 (especially 35, 36, 37 = NC!)
 * NATIVE USB-C (J1): GPIO 19 (D-), GPIO 20 (D+)
 */

#define BB_FW_VERSION       "0.1.0-scaffold"
#define BB_HW_REV           "PCB-V1-CUPRIO-R18"
#define BB_EDITION          "STANDARD"
#define BB_HAS_GPS          0

/* Dual Bottom-Port Digital PDM MEMS Microphones (Infineon IM73D122V01XTMA1)
 * MK1 (Left):  SELECT (pin 4) tied to GND
 * MK2 (Right): SELECT (pin 4) tied to 3V3
 */
#define BB_PIN_PDM_CLK      4
#define BB_PIN_PDM_DATA     6
#define BB_AUDIO_SAMPLE_HZ  16000U
#define BB_AUDIO_BITS       16U
#define BB_AUDIO_CHANNELS   2U

/* microSD Card Slot (J2: HRO TF-01A, 3.3 V native SPI2 w/ 10k pull-ups on PCB) */
#define BB_PIN_SD_CS        10
#define BB_PIN_SD_MOSI      11
#define BB_PIN_SD_CLK       12
#define BB_PIN_SD_MISO      13
#define BB_SD_MOUNT_POINT   "/sdcard"

/* User Interface (SW1 tactile button, D1 green LED w/ 330 ohm resistor) */
#define BB_PIN_BTN_REC      14      /* Active LOW, internal pull-up */
#define BB_BTN_LONG_MS      1200U   /* Hold >=1.2s to start/stop recording */
#define BB_BTN_DEBOUNCE_MS  40U
#define BB_PIN_LED_GREEN    15      /* Active HIGH */

/* Battery Monitor (100k / 100k divider on VBAT -> ADC1_CH0, safe w/ Wi-Fi ON) */
#define BB_PIN_BAT_ADC      1
#define BB_BAT_DIVIDER_NUM  2U
#define BB_BAT_DIVIDER_DEN  1U
#define BB_BAT_STOP_MV      3450U
#define BB_BAT_RECOVER_MV   3600U
