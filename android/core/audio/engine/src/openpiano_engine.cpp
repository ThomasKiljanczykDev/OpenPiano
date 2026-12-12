#include "openpiano_engine.h"

#include "Engine.h"

struct OpenPianoEngine {
    openpiano::Engine engine;
};

extern "C" {

OpenPianoEngine* openpiano_engine_create(void) {
    return new OpenPianoEngine();
}

void openpiano_engine_destroy(OpenPianoEngine* engine) {
    delete engine;
}

bool openpiano_engine_load_soundfont(OpenPianoEngine* engine, const void* data, size_t size) {
    return engine->engine.loadSoundFont(data, size);
}

void openpiano_engine_set_sample_rate(OpenPianoEngine* engine, int32_t sample_rate) {
    engine->engine.setSampleRate(sample_rate);
}

void openpiano_engine_reset(OpenPianoEngine* engine) {
    engine->engine.reset();
}

void openpiano_engine_request_sounds_off(OpenPianoEngine* engine) {
    engine->engine.requestSoundsOff();
}

void openpiano_engine_send(OpenPianoEngine* engine, int32_t packed) {
    engine->engine.send(packed);
}

void openpiano_engine_set_reverb_enabled(OpenPianoEngine* engine, bool enabled) {
    engine->engine.setReverbEnabled(enabled);
}

uint32_t openpiano_engine_dropped_events(const OpenPianoEngine* engine) {
    return engine->engine.droppedEvents();
}

void openpiano_engine_render(OpenPianoEngine* engine, float* interleaved_stereo,
                             int32_t num_frames) {
    engine->engine.render(interleaved_stereo, num_frames);
}

} // extern "C"
