#include <assert.h>
#include <math.h>
#include <stdio.h>
#include <string.h>

#include "../main/gps_nmea.h"

int main(void) {
    /* Real-format valid $GNGGA sentence (Delhi approx 28.6139 N, 77.2090 E) */
    const char *gga = "$GNGGA,083512.00,2836.8340,N,07712.5400,E,1,08,0.95,216.4,M,-34.0,M,,*62";
    assert(bb_nmea_verify_checksum(gga));

    /* Bad checksum rejected */
    const char *bad = "$GNGGA,083512.00,2836.8340,N,07712.5400,E,1,08,0.95,216.4,M,-34.0,M,,*00";
    assert(!bb_nmea_verify_checksum(bad));

    bb_gps_fix_t fix;
    memset(&fix, 0, sizeof(fix));
    assert(bb_nmea_parse_line(gga, &fix));
    assert(fix.valid);
    assert(fabs(fix.lat_deg - 28.6139) < 0.0005);
    assert(fabs(fix.lon_deg - 77.2090) < 0.0005);
    assert(fabs(fix.alt_m - 216.4) < 0.1);
    assert(fabs(fix.hdop - 0.95) < 0.01);
    assert(fix.fix_quality == 1U);
    assert(fix.satellites == 8U);
    assert(strcmp(fix.utc_hhmmss, "083512") == 0);

    char jsonl[256];
    size_t n = bb_gps_format_jsonl(jsonl, sizeof(jsonl), 15000U, &fix);
    assert(n > 0U && strstr(jsonl, "\"valid\":true") != NULL);
    assert(strstr(jsonl, "\"t_ms\":15000") != NULL);

    /* Void fix ($GNRMC with V) marks invalid cleanly */
    const char *rmc_v = "$GNRMC,083515.00,V,,,,,,,241226,,,N*68";
    assert(bb_nmea_verify_checksum(rmc_v));
    assert(bb_nmea_parse_line(rmc_v, &fix));
    assert(!fix.valid);

    printf("ALL GPS NMEA UNIT TESTS PASSED\n");
    return 0;
}
