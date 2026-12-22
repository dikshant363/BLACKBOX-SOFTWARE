# BLACKBOX BLE Communication Protocol (`v0.1.0-PROVISIONAL`)

Status: **PROVISIONAL — NOT FINAL HARDWARE UUIDs!**  
Applies to: **BLACKBOX Standard Edition** & **BLACKBOX GPS Edition**  
Must stay synchronized with `../../../DOCUMENTATION/INTEGRATION_PROTOCOL_SPEC.md` and `blackbox-android/app/src/main/java/com/blackbox/app/core/bluetooth/BleProtocol.kt`.

> **Change Rule:** Neither firmware nor Android may change UUIDs, error codes, or chunk rules independently. Bump `MAJOR.MINOR.PATCH` here first!

## 1. Provisional GATT Service & Characteristics
*(All valid hex UUIDs — marked PROVISIONAL until firmware & hardware sign-off!)*

| Name | UUID (PROVISIONAL) | Access | Purpose |
|---|---|---|---|
| **BLACKBOX Control Service** | `bb000001-5a1e-4c2b-9e10-b1ac4b0c0000` | Service | Primary device service |
| **Device Info** | `bb000001-5a1e-4c2b-9e10-b1ac4b0c0001` | Read | `fw`, `hw_rev`, `proto_ver`, `edition`, `has_gps` |
| **Device State** | `bb000001-5a1e-4c2b-9e10-b1ac4b0c0002` | Read, Notify | `IDLE`, `RECORDING`, `SYNCING`, `LOW_BATTERY`, `ERROR` |
| **Battery Level** | `00002a19-0000-1000-8000-00805f9b34fb` | Read, Notify | Standard Bluetooth SIG Battery % (`0–100`) |
| **Storage Info** | `bb000001-5a1e-4c2b-9e10-b1ac4b0c0004` | Read, Notify | Total MB, Free MB, recording count, FS health |
| **Control Command** | `bb000001-5a1e-4c2b-9e10-b1ac4b0c0005` | Write *(Encrypted Bond)* | `SYNC_START`, `SYNC_STOP`, `SET_TIME`, `MARK_HIGHLIGHT` |
| **Settings** | `bb000001-5a1e-4c2b-9e10-b1ac4b0c0006` | Read, Write *(Encrypted Bond)* | Codec, sample rate, LED level, `gps_enabled`, `gps_interval_s` |
| **Wi-Fi Sync Info** | `bb000001-5a1e-4c2b-9e10-b1ac4b0c0007` | Read, Notify *(Encrypted Bond)* | One-time SoftAP credentials (exchanged ONLY over bonded BLE) |

## 2. Chunked Transfer, Resume & Integrity Rules
1. Every transfer advertises `transferId`, `totalChunks`, and expected `sha256Hex` (lowercase 64-char hex).
2. Each chunk carries `seq` (`0 .. totalChunks - 1`) and raw `bytes`.
3. **Duplicate safety:** Repeated `seq` values are ignored (never double-appended!).
4. **Interrupted-transfer resume:** Receiver computes `missingSequences()` and requests ONLY missing chunk indices.
5. **Integrity gate:** Final assembled bytes are hashed with **SHA-256**. If mismatch → fail with **`E402 CHECKSUM_MISMATCH`** and **DO NOT delete source audio from device!**

## 3. Protocol Compatibility (`MAJOR.MINOR.PATCH`)
- Same **MAJOR** version → compatible (minor fields ignored safely by older apps).
- Different **MAJOR** version → reject commands with **`E901 PROTO_MISMATCH`**.

## 4. Shared Error Codes
`E000 OK` · `E101 SD_MISSING` · `E102 SD_FULL` · `E103 SD_WRITE_FAIL` · `E201 MIC_INIT_FAIL` · `E301 LOW_BATTERY` · `E401 WIFI_TIMEOUT` · `E402 CHECKSUM_MISMATCH` · `E501 GPS_NO_FIX` · `E901 PROTO_MISMATCH`
