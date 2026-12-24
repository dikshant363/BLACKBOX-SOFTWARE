#pragma once

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

typedef struct {
    bool valid;
    double lat_deg;     /* Signed decimal degrees (+N, -S) */
    double lon_deg;     /* Signed decimal degrees (+E, -W) */
    double alt_m;       /* Altitude above mean sea level (from GGA) */
    double hdop;        /* Horizontal dilution of precision (from GGA) */
    uint8_t fix_quality;/* 0=invalid, 1=GPS, 2=DGPS (from GGA) */
    uint8_t satellites; /* Satellites used (from GGA) */
    char utc_hhmmss[10];/* e.g. "083512" */
} bb_gps_fix_t;

/* Verify NMEA XOR checksum between '$' and '*'. Returns false if malformed or mismatch. */
bool bb_nmea_verify_checksum(const char *line);

/* Parse a $GNGGA / $GPGGA or $GNRMC / $GPRMC sentence into *out.
 * Returns true if the sentence had a valid checksum and recognized type. */
bool bb_nmea_parse_line(const char *line, bb_gps_fix_t *out);

/* Format a fix into a single JSON Lines (.gps.jsonl) record.
 * Returns number of bytes written (excluding NUL), or 0 on buffer overflow. */
size_t bb_gps_format_jsonl(char *buf, size_t buf_len, uint32_t offset_ms, const bb_gps_fix_t *fix);
