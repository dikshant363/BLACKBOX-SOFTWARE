#include "gps_nmea.h"

#include <ctype.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static int hex_val(char c) {
    if (c >= '0' && c <= '9') return c - '0';
    c = (char)toupper((unsigned char)c);
    if (c >= 'A' && c <= 'F') return 10 + (c - 'A');
    return -1;
}

bool bb_nmea_verify_checksum(const char *line) {
    if (!line || line[0] != '$') {
        return false;
    }
    uint8_t sum = 0U;
    size_t i = 1U;
    while (line[i] != '\0' && line[i] != '*') {
        sum ^= (uint8_t)line[i];
        i++;
    }
    if (line[i] != '*' || line[i + 1] == '\0' || line[i + 2] == '\0') {
        return false;
    }
    int hi = hex_val(line[i + 1]);
    int lo = hex_val(line[i + 2]);
    if (hi < 0 || lo < 0) {
        return false;
    }
    uint8_t expected = (uint8_t)((hi << 4) | lo);
    return sum == expected;
}

static bool parse_ddmm(const char *coord, char hemi, double *out_deg) {
    if (!coord || coord[0] == '\0' || !out_deg) {
        return false;
    }
    double raw = strtod(coord, NULL);
    int deg = (int)(raw / 100.0);
    double mins = raw - (double)deg * 100.0;
    double val = (double)deg + mins / 60.0;
    if (hemi == 'S' || hemi == 'W') {
        val = -val;
    } else if (hemi != 'N' && hemi != 'E') {
        return false;
    }
    *out_deg = val;
    return true;
}

static size_t split_fields(char *buf, char *fields[], size_t max_fields) {
    size_t n = 0U;
    char *p = buf;
    while (n < max_fields) {
        fields[n++] = p;
        while (*p != '\0' && *p != ',' && *p != '*') {
            p++;
        }
        if (*p == ',') {
            *p++ = '\0';
        } else {
            *p = '\0';
            break;
        }
    }
    return n;
}

static void copy_hhmmss(char dst[10], const char *src) {
    size_t n = 0U;
    while (src && src[n] != '\0' && src[n] != '.' && n < 6U) {
        dst[n] = src[n];
        n++;
    }
    dst[n] = '\0';
}

bool bb_nmea_parse_line(const char *line, bb_gps_fix_t *out) {
    if (!out || !bb_nmea_verify_checksum(line)) {
        return false;
    }
    char copy[128];
    size_t len = strlen(line);
    if (len >= sizeof(copy)) {
        return false;
    }
    memcpy(copy, line, len + 1U);

    char *f[20];
    size_t nf = split_fields(copy + 1, f, 20U);
    if (nf < 10U) {
        return false;
    }

    if (strcmp(f[0], "GNGGA") == 0 || strcmp(f[0], "GPGGA") == 0) {
        copy_hhmmss(out->utc_hhmmss, f[1]);
        out->fix_quality = (uint8_t)strtoul(f[6], NULL, 10);
        out->satellites = (uint8_t)strtoul(f[7], NULL, 10);
        out->hdop = strtod(f[8], NULL);
        out->alt_m = strtod(f[9], NULL);
        if (out->fix_quality > 0U &&
            parse_ddmm(f[2], f[3][0], &out->lat_deg) &&
            parse_ddmm(f[4], f[5][0], &out->lon_deg)) {
            out->valid = true;
        } else {
            out->valid = false;
        }
        return true;
    }

    if (strcmp(f[0], "GNRMC") == 0 || strcmp(f[0], "GPRMC") == 0) {
        copy_hhmmss(out->utc_hhmmss, f[1]);
        if (f[2][0] == 'A' &&
            parse_ddmm(f[3], f[4][0], &out->lat_deg) &&
            parse_ddmm(f[5], f[6][0], &out->lon_deg)) {
            out->valid = true;
        } else {
            out->valid = false;
        }
        return true;
    }

    return false;
}

size_t bb_gps_format_jsonl(char *buf, size_t buf_len, uint32_t offset_ms, const bb_gps_fix_t *fix) {
    if (!buf || buf_len == 0U || !fix) {
        return 0U;
    }
    int n;
    if (fix->valid) {
        n = snprintf(
            buf, buf_len,
            "{\"t_ms\":%lu,\"utc\":\"%s\",\"valid\":true,\"lat\":%.6f,\"lon\":%.6f,\"alt_m\":%.1f,\"sats\":%u,\"hdop\":%.2f}\n",
            (unsigned long)offset_ms, fix->utc_hhmmss,
            fix->lat_deg, fix->lon_deg, fix->alt_m,
            (unsigned)fix->satellites, fix->hdop
        );
    } else {
        n = snprintf(
            buf, buf_len,
            "{\"t_ms\":%lu,\"utc\":\"%s\",\"valid\":false,\"sats\":%u}\n",
            (unsigned long)offset_ms, fix->utc_hhmmss, (unsigned)fix->satellites
        );
    }
    if (n < 0 || (size_t)n >= buf_len) {
        return 0U;
    }
    return (size_t)n;
}
