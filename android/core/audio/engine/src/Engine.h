#pragma once

#include <atomic>
#include <cstddef>
#include <cstdint>

#include "LockFreeQueue.h"
#include "MidiMessage.h"
#include "SynthEngine.h"

namespace openpiano {

constexpr uint32_t kQueueCapacity = 1024;

/// The platform-neutral engine behind openpiano_engine.h: the event queue and the synth.
class Engine {
public:
    bool loadSoundFont(const void* data, size_t size) { return synth_.load(data, size); }
    void setSampleRate(int32_t sampleRate) { synth_.setOutput(sampleRate); }

    void reset() {
        MidiMessage discarded;
        while (queue_.pop(discarded)) {
        }
        requestSoundsOff();
    }

    void requestSoundsOff() { soundsOffPending_.store(true, std::memory_order_release); }
    void send(int32_t packed) { queue_.push(MidiMessage{packed}); }
    void setReverbEnabled(bool enabled) { synth_.setReverbEnabled(enabled); }
    uint32_t droppedEvents() const { return queue_.droppedCount(); }

    void render(float* interleavedStereo, int32_t numFrames) {
        if (soundsOffPending_.exchange(false, std::memory_order_acq_rel)) {
            synth_.allSoundsOff();
        }
        MidiMessage message;
        while (queue_.pop(message)) {
            synth_.apply(message);
        }
        synth_.render(interleavedStereo, numFrames);
    }

private:
    SynthEngine synth_;
    LockFreeQueue<MidiMessage, kQueueCapacity> queue_;
    /// Set off the audio thread; consumed by the audio thread before the next render.
    std::atomic<bool> soundsOffPending_{false};
};

} // namespace openpiano
