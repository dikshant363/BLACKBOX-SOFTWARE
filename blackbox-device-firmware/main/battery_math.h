#pragma once

#include <stdbool.h>
#include <stdint.h>

/* Convert calibrated ADC pin millivolts through the 100k/100k divider to VBAT mV. */
uint32_t bb_battery_adc_to_mv(uint32_t adc_mv, uint32_t num, uint32_t den);

/* Estimate single-cell LiPo percentage (0..100) from pack voltage in mV. */
uint8_t bb_battery_mv_to_pct(uint32_t vbat_mv);

/* Hysteresis check: stops recording below stop_mv; recovers only above recover_mv. */
bool bb_battery_update_low_flag(bool was_low, uint32_t vbat_mv, uint32_t stop_mv, uint32_t recover_mv);
