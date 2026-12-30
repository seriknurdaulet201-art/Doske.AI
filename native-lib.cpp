#include <jni.h>
#include <string>

extern "C" JNIEXPORT jstring JNICALL
Java_com_doske_ai_MainActivity_nativeStatus(JNIEnv* env, jobject) {
    std::string status = "DOSKE C++ module: ready";
    return env->NewStringUTF(status.c_str());
}
