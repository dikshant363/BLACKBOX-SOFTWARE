#include "wav_format.h"
#include <string.h>

static void write_le16(uint8_t *p, uint16_t v) {
    p[0] = (uint8_t)(v & 0xFFU);
    p[1] = (uint8_t)((v >> 8) & 0xFFU);
}

static void write_le32(uint8_t *p, uint32_t v) {
    p[0] = (uint8_t)(v & 0xFFU);
    p[1] = (uint8_t)((v >> 8) & 0xFFU);
    p[2] = (uint8_t)((v >> 16) & 0xFFU);
    p[3] = (uint8_t)((v >> 24) & 0xFFU);
}

void bb_wav_write_header(
    uint8_t out[BB_WAV_HEADER_BYTES],
    uint32_t sample_rate_hz,
    uint16_t channels,
    uint16_t bits_per_sample,
    uint32_t data_bytes
) {
    const uint16_t block_align = (uint16_t)(channels * (bits_per_sample / 8U));
    const uint32_t byte_rate = sample_rate_hz * block_align;

    memcpy(out + 0,  "RIFF", 4);
    write_le32(out + 4, 36U + data_bytes);
    memcpy(out + 8,  "WAVE", 4);
    memcpy(out + 12, "fmt ", 4);
    write_le32(out + 16, 16U);              /* PCM subchunk size */
    write_le16(out + 20, 1U);               /* AudioFormat = PCM */
    write_le16(out + 22, channels);
    write_le32(out + 24, sample_rate_hz);
    write_le32(out + 28, byte_rate);
    write_le16(out + 32, block_align);
    write_le16(out + 34, bits_per_sample);
    memcpy(out + 36, "data", 4);
    write_le32(out + 40, data_bytes);
}

void bb_wav_patch_sizes(uint8_t hdr[BB_WAV_HEADER_BYTES], uint32_t data_bytes) {
    write_le32(hdr + 4, 36U + data_bytes);
    write_le32(hdr + 40, data_bytes);
}
