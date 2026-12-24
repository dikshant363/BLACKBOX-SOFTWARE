#include "recorder_sm.h"
#include "ble_protocol.h"

void bb_recorder_init(bb_recorder_t *r) {
    r->state = BB_STATE_IDLE;
    r->highlights = 0U;
    r->last_error = BB_ERR_OK;
}

const char *bb_state_name(bb_state_t s) {
    switch (s) {
        case BB_STATE_IDLE:        return "IDLE";
        case BB_STATE_RECORDING:   return "RECORDING";
        case BB_STATE_SYNCING:     return "SYNCING";
        case BB_STATE_LOW_BATTERY: return "LOW_BATTERY";
        case BB_STATE_ERROR:       return "ERROR";
        default:                   return "ERROR";
    }
}

bb_state_t bb_recorder_step(bb_recorder_t *r, bb_event_t evt, const char *err_code) {
    switch (evt) {
        case BB_EVT_FAULT:
            r->state = BB_STATE_ERROR;
            r->last_error = err_code ? err_code : BB_ERR_SD_WRITE_FAIL;
            break;

        case BB_EVT_RECOVER:
            if (r->state == BB_STATE_ERROR) {
                r->state = BB_STATE_IDLE;
                r->last_error = BB_ERR_OK;
            }
            break;

        case BB_EVT_LOW_BAT_TRIGGER:
            r->state = BB_STATE_LOW_BATTERY;
            r->last_error = BB_ERR_LOW_BATTERY;
            break;

        case BB_EVT_LOW_BAT_CLEAR:
            if (r->state == BB_STATE_LOW_BATTERY) {
                r->state = BB_STATE_IDLE;
                r->last_error = BB_ERR_OK;
            }
            break;

        case BB_EVT_LONG_PRESS:
            if (r->state == BB_STATE_IDLE) {
                r->state = BB_STATE_RECORDING;
                r->highlights = 0U;
                r->last_error = BB_ERR_OK;
            } else if (r->state == BB_STATE_RECORDING) {
                r->state = BB_STATE_IDLE;
            }
            break;

        case BB_EVT_SHORT_PRESS:
            if (r->state == BB_STATE_RECORDING) {
                r->highlights++;
            }
            break;

        case BB_EVT_SYNC_START:
            if (r->state == BB_STATE_IDLE) {
                r->state = BB_STATE_SYNCING;
            }
            break;

        case BB_EVT_SYNC_STOP:
            if (r->state == BB_STATE_SYNCING) {
                r->state = BB_STATE_IDLE;
            }
            break;
    }
    return r->state;
}
