#pragma once

/*
 * Synced verbatim with:
 *   BLACKBOX-WORKSPACE/docs/ble-protocol/BLACKBOX_BLE_PROTOCOL.md (v0.1.0-PROVISIONAL)
 * Do NOT change UUIDs or error codes here without bumping the spec doc first.
 */

#define BB_PROTO_VERSION          "0.1.0-PROVISIONAL"
#define BB_PROTO_MAJOR            0

#define BB_UUID_CONTROL_SERVICE   "bb000001-5a1e-4c2b-9e10-b1ac4b0c0000"
#define BB_UUID_DEVICE_INFO       "bb000001-5a1e-4c2b-9e10-b1ac4b0c0001"
#define BB_UUID_DEVICE_STATE      "bb000001-5a1e-4c2b-9e10-b1ac4b0c0002"
#define BB_UUID_BATTERY_LEVEL     "00002a19-0000-1000-8000-00805f9b34fb"
#define BB_UUID_STORAGE_INFO      "bb000001-5a1e-4c2b-9e10-b1ac4b0c0004"
#define BB_UUID_CONTROL_CMD       "bb000001-5a1e-4c2b-9e10-b1ac4b0c0005"
#define BB_UUID_SETTINGS          "bb000001-5a1e-4c2b-9e10-b1ac4b0c0006"
#define BB_UUID_WIFI_SYNC_INFO    "bb000001-5a1e-4c2b-9e10-b1ac4b0c0007"

/* Shared error codes */
#define BB_ERR_OK                 "E000"
#define BB_ERR_SD_MISSING         "E101"
#define BB_ERR_SD_FULL            "E102"
#define BB_ERR_SD_WRITE_FAIL      "E103"
#define BB_ERR_MIC_INIT_FAIL      "E201"
#define BB_ERR_LOW_BATTERY        "E301"
#define BB_ERR_WIFI_TIMEOUT       "E401"
#define BB_ERR_CHECKSUM_MISMATCH  "E402"
#define BB_ERR_GPS_NO_FIX         "E501"
#define BB_ERR_PROTO_MISMATCH     "E901"
