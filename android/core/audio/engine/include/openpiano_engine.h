#ifndef OPENPIANO_ENGINE_H
#define OPENPIANO_ENGINE_H

/*
 * The only boundary into the synth engine. Kotlin/Native cinterop reads C headers, not C++.
 *
 * Threads: one producer thread calls openpiano_engine_send. The audio thread calls
 * openpiano_engine_render. Functions marked "output stopped" run only while no render call can
 * happen.
 */

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct OpenPianoEngine OpenPianoEngine;

OpenPianoEngine* openpiano_engine_create(void);

/* Output stopped. */
void openpiano_engine_destroy(OpenPianoEngine* engine);

/* Output stopped. Blocking: decodes the SF2 or SF3 sound bank. The engine copies what it needs. */
bool openpiano_engine_load_soundfont(OpenPianoEngine* engine, const void* data, size_t size);

/* Output stopped. */
void openpiano_engine_set_sample_rate(OpenPianoEngine* engine, int32_t sample_rate);

/*
 * Output stopped. Discards queued messages. The next render cuts every voice with no release tail.
 */
void openpiano_engine_reset(OpenPianoEngine* engine);

/*
 * Any thread. The next render cuts every voice with no release tail. Use after the output sample
 * rate changes.
 */
void openpiano_engine_request_sounds_off(OpenPianoEngine* engine);

/*
 * Producer thread. Queues a MIDI 1.0 channel message packed as (status << 16) | (data1 << 8) |
 * data2. Never blocks: a full queue drops the message and counts it.
 */
void openpiano_engine_send(OpenPianoEngine* engine, int32_t packed);

/* Any thread. */
void openpiano_engine_set_reverb_enabled(OpenPianoEngine* engine, bool enabled);

/* Any thread. */
uint32_t openpiano_engine_dropped_events(const OpenPianoEngine* engine);

/*
 * Audio thread. Applies the queued messages, then writes num_frames interleaved stereo float
 * frames. Does not allocate, lock, sleep, or do I/O.
 */
void openpiano_engine_render(OpenPianoEngine* engine, float* interleaved_stereo,
                             int32_t num_frames);

#ifdef __cplusplus
}
#endif

#endif
