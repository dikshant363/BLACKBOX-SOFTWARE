# blackbox-device-firmware

ESP-IDF v5.x firmware scaffold for **BLACKBOX Standard Edition** (`ESP32-S3-WROOM-1-N16R8`), wired to the exact signed-off Cuprio PCB v1 pin map ([PCB_V1_CUPRIO_SUMMARY.md](../../HARDWARE/STANDARD/PCB_V1_CUPRIO_SUMMARY.md), board `002f4f8a-f2fc-4694-b424-150c1b830770`, rev `18`).

## Verification Status (Honest)
- **Pure-C core modules** (`wav_format.c`, `battery_math.c`, `recorder_sm.c`, `board_config.h`, `ble_protocol.h`): **Compiled & unit-tested on host** via `clang -Wall -Wextra -Werror`.
- **Full ESP32-S3 firmware build (`idf.py build`):** **`NOT RUN`** — ESP-IDF is not installed on this Mac yet.
- **BLE GATT / Wi-Fi Sync / Power-loss bench test:** Not implemented / not tested on physical hardware yet.

## Hardware Pin Map (Synced to Cuprio PCB v1 rev 18)
| Function | GPIO | Hardware Note |
|---|---|---|
| PDM Mic `CLK` | `GPIO 4` | Shared to `MK1` & `MK2` (`IM73D122V01XTMA1`) |
| PDM Mic `DATA` | `GPIO 6` | `MK1` `SELECT=GND` (L), `MK2` `SELECT=3V3` (R) |
| microSD `CS / MOSI / CLK / MISO` | `GPIO 10 / 11 / 12 / 13` | 3.3 V native SPI2 (`TF-01A`) w/ 10 kΩ pull-ups |
| Record / Highlight Button (`SW1`) | `GPIO 14` | Active LOW, internal pull-up (≥1.2 s = start/stop, short = highlight) |
| Status LED (`D1`) | `GPIO 15` | Active HIGH via 330 Ω (`KT-0805G`) |
| Battery ADC (`ADC1_CH0`) | `GPIO 1` | 100 kΩ / 100 kΩ divider (`2×`) |
| USB `D− / D+` | `GPIO 19 / 20` | Native USB-C (`J1`) w/ `USBLC6-2SC6` ESD |
| Forbidden (`NC`) | `GPIO 35, 36, 37` | Reserved internally for 8 MB Octal PSRAM |

## Run Host Unit Tests (Works Without ESP-IDF)
```bash
clang -Wall -Wextra -Werror -std=c11 \
  main/wav_format.c main/battery_math.c main/recorder_sm.c tests/test_core.c \
  -o /tmp/bb_fw_tests && /tmp/bb_fw_tests
```

## Build for ESP32-S3 (After Installing ESP-IDF v5.x)
```bash
idf.py set-target esp32s3
idf.py build
idf.py -p /dev/cu.usbmodem* flash monitor
```
