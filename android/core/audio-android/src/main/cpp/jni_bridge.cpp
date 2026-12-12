#include <jni.h>

#include <algorithm>
#include <cmath>
#include <memory>
#include <vector>

#include "OboeAudioEngine.h"
#include "openpiano_engine.h"
#include "openpiano_engine_selftest.h"

namespace {

openpiano::OboeAudioEngine* engineOf(jlong handle) {
    return reinterpret_cast<openpiano::OboeAudioEngine*>(handle);
}

/// Null on success, the failure description otherwise.
jstring selfTestResult(JNIEnv* env, const char* failure) {
    return failure == nullptr ? nullptr : env->NewStringUTF(failure);
}

constexpr int kNoteOff = 0x80;
constexpr int kNoteOn = 0x90;
constexpr int kControlChange = 0xB0;

struct EngineDeleter {
    void operator()(OpenPianoEngine* engine) const { openpiano_engine_destroy(engine); }
};

using ProbeEngine = std::unique_ptr<OpenPianoEngine, EngineDeleter>;

constexpr int32_t kProbeSampleRate = 48000;
constexpr int32_t kProbeBurstFrames = 192;
constexpr int32_t kProbeBursts = kProbeSampleRate / kProbeBurstFrames;
constexpr int kProbeVelocity = 100;

/// An offline engine with the soundfont loaded at the probe sample rate. Null if decoding failed.
ProbeEngine loadProbeEngine(JNIEnv* env, jbyteArray soundFont) {
    ProbeEngine engine(openpiano_engine_create());
    const jsize size = env->GetArrayLength(soundFont);
    jbyte* bytes = env->GetByteArrayElements(soundFont, nullptr);
    if (bytes == nullptr) {
        return nullptr;
    }
    const bool loaded =
        openpiano_engine_load_soundfont(engine.get(), bytes, static_cast<size_t>(size));
    env->ReleaseByteArrayElements(soundFont, bytes, JNI_ABORT);
    if (!loaded) {
        return nullptr;
    }
    openpiano_engine_set_sample_rate(engine.get(), kProbeSampleRate);
    return engine;
}

/// Queues the messages; the next render applies them before it renders.
void sendNoteMessages(JNIEnv* env, OpenPianoEngine* engine, jintArray notes, int status) {
    const jsize noteCount = env->GetArrayLength(notes);
    jint* noteValues = env->GetIntArrayElements(notes, nullptr);
    for (jsize i = 0; i < noteCount; ++i) {
        openpiano_engine_send(engine, (status << 16) | (noteValues[i] << 8) | kProbeVelocity);
    }
    env->ReleaseIntArrayElements(notes, noteValues, JNI_ABORT);
}

/// Renders numBursts offline through the given engine and returns the loudest sample.
float renderPeakAmplitude(OpenPianoEngine* engine, int32_t numBursts) {
    std::vector<float> buffer(static_cast<size_t>(kProbeBurstFrames) * 2);
    float peak = 0.0f;
    for (int32_t burst = 0; burst < numBursts; ++burst) {
        std::fill(buffer.begin(), buffer.end(), 0.0f);
        openpiano_engine_render(engine, buffer.data(), kProbeBurstFrames);
        for (const float sample : buffer) {
            peak = std::max(peak, std::abs(sample));
        }
    }
    return peak;
}

/// Renders one second offline and reports the loudest sample. An empty note list must be silence.
float peakAmplitude(JNIEnv* env, jbyteArray soundFont, jintArray notes, bool reverbEnabled) {
    ProbeEngine engine = loadProbeEngine(env, soundFont);
    if (engine == nullptr) {
        return -1.0f;
    }
    openpiano_engine_set_reverb_enabled(engine.get(), reverbEnabled);
    sendNoteMessages(env, engine.get(), notes, kNoteOn);
    return renderPeakAmplitude(engine.get(), kProbeBursts);
}

/// Holds notes down for sustainBursts, releases them, then reports the loudest sample rendered
/// over the following releaseBursts.
float releasePeakAmplitude(JNIEnv* env, jbyteArray soundFont, jintArray notes,
                           int32_t sustainBursts, int32_t releaseBursts, bool reverbEnabled) {
    ProbeEngine engine = loadProbeEngine(env, soundFont);
    if (engine == nullptr) {
        return -1.0f;
    }
    openpiano_engine_set_reverb_enabled(engine.get(), reverbEnabled);
    sendNoteMessages(env, engine.get(), notes, kNoteOn);
    renderPeakAmplitude(engine.get(), sustainBursts);
    sendNoteMessages(env, engine.get(), notes, kNoteOff);
    return renderPeakAmplitude(engine.get(), releaseBursts);
}

/// Holds notes down for sustainBursts, sends one control change on channel 0, renders
/// settleBursts, then reports the loudest dry sample over the following measureBursts.
float controlChangePeakAmplitude(JNIEnv* env, jbyteArray soundFont, jintArray notes, int controller,
                                 int32_t sustainBursts, int32_t settleBursts,
                                 int32_t measureBursts) {
    ProbeEngine engine = loadProbeEngine(env, soundFont);
    if (engine == nullptr) {
        return -1.0f;
    }
    openpiano_engine_set_reverb_enabled(engine.get(), false);
    sendNoteMessages(env, engine.get(), notes, kNoteOn);
    renderPeakAmplitude(engine.get(), sustainBursts);
    openpiano_engine_send(engine.get(), (kControlChange << 16) | (controller << 8));
    renderPeakAmplitude(engine.get(), settleBursts);
    return renderPeakAmplitude(engine.get(), measureBursts);
}

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_OboeAudioEngine_nativeCreate(JNIEnv*, jobject) {
    return reinterpret_cast<jlong>(new openpiano::OboeAudioEngine());
}

JNIEXPORT jboolean JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_OboeAudioEngine_nativeLoadSoundFont(
    JNIEnv* env, jobject, jlong handle, jbyteArray data) {
    const jsize size = env->GetArrayLength(data);
    jbyte* bytes = env->GetByteArrayElements(data, nullptr);
    if (bytes == nullptr) {
        return JNI_FALSE;
    }
    const bool loaded = engineOf(handle)->loadSoundFont(bytes, static_cast<size_t>(size));
    env->ReleaseByteArrayElements(data, bytes, JNI_ABORT);
    return static_cast<jboolean>(loaded);
}

JNIEXPORT jboolean JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_OboeAudioEngine_nativeStart(JNIEnv*, jobject,
                                                                             jlong handle) {
    return static_cast<jboolean>(engineOf(handle)->start());
}

JNIEXPORT void JNICALL Java_dev_thomas_1kiljanczyk_openpiano_core_audio_OboeAudioEngine_nativeStop(
    JNIEnv*, jobject, jlong handle) {
    engineOf(handle)->stop();
}

JNIEXPORT void JNICALL Java_dev_thomas_1kiljanczyk_openpiano_core_audio_OboeAudioEngine_nativeSend(
    JNIEnv*, jobject, jlong handle, jint packed) {
    engineOf(handle)->send(packed);
}

JNIEXPORT void JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_OboeAudioEngine_nativeSetReverbEnabled(
    JNIEnv*, jobject, jlong handle, jboolean enabled) {
    engineOf(handle)->setReverbEnabled(enabled == JNI_TRUE);
}

JNIEXPORT jintArray JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_OboeAudioEngine_nativeStats(JNIEnv* env, jobject,
                                                                             jlong handle) {
    openpiano::OboeAudioEngine* engine = engineOf(handle);
    jint values[]{engine->sampleRate(), engine->framesPerBurst(),
                  static_cast<jint>(engine->isExclusive()), engine->xRunCount(),
                  static_cast<jint>(engine->droppedEvents())};
    jintArray array = env->NewIntArray(5);
    env->SetIntArrayRegion(array, 0, 5, values);
    return array;
}

JNIEXPORT jstring JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_NativeQueueSelfTest_nativeFifoOrder(JNIEnv* env,
                                                                                     jobject) {
    return selfTestResult(env, openpiano_selftest_queue_fifo_order());
}

JNIEXPORT jstring JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_NativeQueueSelfTest_nativeDropWhenFull(JNIEnv* env,
                                                                                        jobject) {
    return selfTestResult(env, openpiano_selftest_queue_drop_when_full());
}

JNIEXPORT jstring JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_NativeQueueSelfTest_nativeNoDropUnderLoad(
    JNIEnv* env, jobject) {
    return selfTestResult(env, openpiano_selftest_queue_no_drop_under_load());
}

JNIEXPORT jfloat JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_NativeSynthProbe_nativePeakAmplitude(
    JNIEnv* env, jobject, jbyteArray soundFont, jintArray notes, jboolean reverbEnabled) {
    return peakAmplitude(env, soundFont, notes, reverbEnabled == JNI_TRUE);
}

JNIEXPORT jfloat JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_NativeSynthProbe_nativeReleasePeakAmplitude(
    JNIEnv* env, jobject, jbyteArray soundFont, jintArray notes, jint sustainBursts,
    jint releaseBursts, jboolean reverbEnabled) {
    return releasePeakAmplitude(env, soundFont, notes, sustainBursts, releaseBursts,
                                reverbEnabled == JNI_TRUE);
}

JNIEXPORT jfloat JNICALL
Java_dev_thomas_1kiljanczyk_openpiano_core_audio_NativeSynthProbe_nativeControlChangePeakAmplitude(
    JNIEnv* env, jobject, jbyteArray soundFont, jintArray notes, jint controller,
    jint sustainBursts, jint settleBursts, jint measureBursts) {
    return controlChangePeakAmplitude(env, soundFont, notes, controller, sustainBursts,
                                      settleBursts, measureBursts);
}

} // extern "C"
