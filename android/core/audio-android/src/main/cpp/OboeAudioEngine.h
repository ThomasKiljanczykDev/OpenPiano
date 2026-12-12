#pragma once

#include <atomic>
#include <cstddef>
#include <cstdint>
#include <memory>
#include <mutex>

#include <oboe/LatencyTuner.h>
#include <oboe/Oboe.h>

#include "openpiano_engine.h"

namespace openpiano {

class OboeAudioEngine : public oboe::AudioStreamDataCallback,
                        public oboe::AudioStreamErrorCallback {
public:
    OboeAudioEngine();
    ~OboeAudioEngine() override;

    OboeAudioEngine(const OboeAudioEngine&) = delete;
    OboeAudioEngine& operator=(const OboeAudioEngine&) = delete;

    /// Blocking. Decodes the soundfont; call from a background thread with the stream stopped.
    bool loadSoundFont(const void* data, size_t size);

    bool start();
    void stop();

    /// Enqueue a packed MIDI 1.0 channel message. Never blocks; a full queue drops.
    void send(int32_t packed);

    /// Safe to call from any thread.
    void setReverbEnabled(bool enabled) { openpiano_engine_set_reverb_enabled(engine_, enabled); }

    int32_t sampleRate() const;
    int32_t framesPerBurst() const;
    bool isExclusive() const;
    int32_t xRunCount() const;
    uint32_t droppedEvents() const { return openpiano_engine_dropped_events(engine_); }

    oboe::DataCallbackResult onAudioReady(oboe::AudioStream* stream, void* audioData,
                                          int32_t numFrames) override;
    void onErrorAfterClose(oboe::AudioStream* stream, oboe::Result error) override;

private:
    bool openStream();
    void closeStream();

    /// Guards stream lifecycle only. Never taken on the audio thread.
    mutable std::mutex streamLock_;
    std::shared_ptr<oboe::AudioStream> stream_;
    /// Grows the buffer after an underrun. Only touched while the stream is stopped
    /// or from the audio thread.
    std::unique_ptr<oboe::LatencyTuner> latencyTuner_;
    OpenPianoEngine* engine_;
    std::atomic<bool> running_{false};
};

} // namespace openpiano
