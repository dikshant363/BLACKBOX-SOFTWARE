#include "battery_math.h"

typedef struct {
    uint32_t mv;
    uint8_t pct;
} lipo_point_t;

/* Approximate resting 1S LiPo discharge table (3.30 V .. 4.20 V). */
static const lipo_point_t k_lipo_curve[] = {
    {3300U,   0U},
    {3500U,   5U},
    {3600U,  10U},
    {3700U,  25U},
    {3750U,  35U},
    {3800U,  50U},
    {3850U,  60U},
    {3900U,  70U},
    {3980U,  80U},
    {4060U,  90U},
    {4200U, 100U},
};

uint32_t bb_battery_adc_to_mv(uint32_t adc_mv, uint32_t num, uint32_t den) {
    if (den == 0U) {
        return 0U;
    }
    return (adc_mv * num) / den;
}

uint8_t bb_battery_mv_to_pct(uint32_t vbat_mv) {
    const unsigned n = (unsigned)(sizeof(k_lipo_curve) / sizeof(k_lipo_curve[0]));
    if (vbat_mv <= k_lipo_curve[0].mv) {
        return 0U;
    }
    if (vbat_mv >= k_lipo_curve[n - 1U].mv) {
        return 100U;
    }
    for (unsigned i = 1U; i < n; i++) {
        if (vbat_mv <= k_lipo_curve[i].mv) {
            const uint32_t lo_mv = k_lipo_curve[i - 1U].mv;
            const uint32_t hi_mv = k_lipo_curve[i].mv;
            const uint32_t lo_pct = k_lipo_curve[i - 1U].pct;
            const uint32_t hi_pct = k_lipo_curve[i].pct;
            return (uint8_t)(lo_pct + ((vbat_mv - lo_mv) * (hi_pct - lo_pct)) / (hi_mv - lo_mv));
        }
    }
    return 100U;
}

bool bb_battery_update_low_flag(bool was_low, uint32_t vbat_mv, uint32_t stop_mv, uint32_t recover_mv) {
    if (vbat_mv < stop_mv) {
        return true;
    }
    if (was_low && vbat_mv >= recover_mv) {
        return false;
    }
    return was_low;
}
