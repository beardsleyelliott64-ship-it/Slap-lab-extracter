#include <jni.h>
#include "loader_core.h"
extern "C" JNIEXPORT jstring JNICALL
Java_com_phantom_injector_HostService_load(JNIEnv* env, jclass, jstring path) {
    const char* p = env->GetStringUTFChars(path, nullptr);
    std::string r = loadPlugin(p);
    env->ReleaseStringUTFChars(path, p);
    return env->NewStringUTF(r.c_str());
}
