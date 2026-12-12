#ifndef OPENPIANO_ENGINE_SELFTEST_H
#define OPENPIANO_ENGINE_SELFTEST_H

/*
 * Diagnostics over the engine's internal SPSC queue. Each function returns NULL when the property
 * holds and a failure description otherwise. The description stays valid until the next call on
 * the same thread. Nothing in the audio path calls these functions.
 */

#ifdef __cplusplus
extern "C" {
#endif

const char* openpiano_selftest_queue_fifo_order(void);

const char* openpiano_selftest_queue_drop_when_full(void);

const char* openpiano_selftest_queue_no_drop_under_load(void);

#ifdef __cplusplus
}
#endif

#endif
