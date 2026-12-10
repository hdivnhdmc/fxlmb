#ifndef FXNL_BRIDGE_H
#define FXNL_BRIDGE_H

#include <jni.h>
#include <android/native_window.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef int (*JLI_Launch_func)(
    int argc, char **argv,
    int jargc, const char **jargv,
    int appclassc, const char **appclassv,
    const char *fullversion,
    const char *dotversion,
    const char *pname,
    const char *lname,
    jboolean javaargs,
    jboolean cpwildcard,
    jboolean javaw,
    jint ergo
);

JNIEXPORT jboolean JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeInit(
    JNIEnv *env, jclass clazz, jstring runtimeDir, jstring rendererLib);

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSetEnv(
    JNIEnv *env, jclass clazz, jstring key, jstring value);

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSetSurface(
    JNIEnv *env, jclass clazz, jobject surface, jint width, jint height);

JNIEXPORT jint JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeLaunchJvm(
    JNIEnv *env, jclass clazz, jstring libJliPath, jobjectArray args, jstring workDir);

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSendKey(
    JNIEnv *env, jclass clazz, jint keyCode, jchar keyChar, jboolean isDown, jint mods);

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSendMouseButton(
    JNIEnv *env, jclass clazz, jint button, jboolean isDown);

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSendCursorPos(
    JNIEnv *env, jclass clazz, jdouble x, jdouble y);

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeShutdown(
    JNIEnv *env, jclass clazz);

#ifdef __cplusplus
}
#endif

#endif // FXNL_BRIDGE_H
