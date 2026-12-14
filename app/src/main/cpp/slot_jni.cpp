#include <jni.h>
#include "engine.h"

extern "C" JNIEXPORT jlongArray JNICALL
Java_com_pilot_slot_MultiLineMatchEngine_nativeSpin(JNIEnv* env, jclass, jintArray jlines, jlong bet) {
    static std::mt19937 rng{std::random_device{}()};
    std::vector<jint> lines(env->GetArrayLength(jlines));
    env->GetIntArrayRegion(jlines, 0, lines.size(), lines.data());
    auto r = spinReels(rng, lines.data(), (int) lines.size() / 5, bet);
    std::vector<jlong> j(r.begin(), r.end());
    jlongArray out = env->NewLongArray(j.size());
    if (out) env->SetLongArrayRegion(out, 0, j.size(), j.data());
    return out;
}
