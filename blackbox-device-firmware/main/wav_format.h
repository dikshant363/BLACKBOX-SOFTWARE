#pragma once

#include <stdint.h>

#define BB_WAV_HEADER_BYTES 44U

/* Build a standard little-endian 44-byte RIFF/WAVE PCM header. */
void bb_wav_write_header(
    uint8_t out[BB_WAV_HEADER_BYTES],
    uint32_t sample_rate_hz,
    uint16_t channels,
    uint16_t bits_per_sample,
    uint32_t data_bytes
);

/* Patch RIFF chunk size (offset 4) and data chunk size (offset 40) safely. */
void bb_wav_patch_sizes(uint8_t hdr[BB_WAV_HEADER_BYTES], uint32_t data_bytes);
