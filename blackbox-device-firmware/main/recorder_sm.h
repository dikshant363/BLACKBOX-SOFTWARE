#pragma once

#include <stdint.h>

typedef enum {
    BB_STATE_IDLE = 0,
    BB_STATE_RECORDING,
    BB_STATE_SYNCING,
    BB_STATE_LOW_BATTERY,
    BB_STATE_ERROR,
} bb_state_t;

typedef enum {
    BB_EVT_LONG_PRESS = 0,
    BB_EVT_SHORT_PRESS,
    BB_EVT_LOW_BAT_TRIGGER,
    BB_EVT_LOW_BAT_CLEAR,
    BB_EVT_SYNC_START,
    BB_EVT_SYNC_STOP,
    BB_EVT_FAULT,
    BB_EVT_RECOVER,
} bb_event_t;

typedef struct {
    bb_state_t state;
    uint32_t highlights;
    const char *last_error; /* "E000" when healthy */
} bb_recorder_t;

void bb_recorder_init(bb_recorder_t *r);
const char *bb_state_name(bb_state_t s);
bb_state_t bb_recorder_step(bb_recorder_t *r, bb_event_t evt, const char *err_code);
