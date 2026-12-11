#include <stdio.h>
#include "fxnl_bridge.h"
#include <android/log.h>
#include <android/native_window_jni.h>
#include <dlfcn.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <pthread.h>

#define LOG_TAG "FXNL_NATIVE"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static ANativeWindow *g_window = NULL;
static void *g_renderer_handle = NULL;
static void *g_glfw_handle = NULL;
static char g_runtime_dir[512] = {0};
static int g_window_width = 0;
static int g_window_height = 0;
static pthread_mutex_t g_bridge_lock = PTHREAD_MUTEX_INITIALIZER;

typedef void (*fxnl_glfw_set_window_t)(ANativeWindow *win, int w, int h);
typedef void (*fxnl_input_key_t)(int key, int scancode, int action, int mods);
typedef void (*fxnl_input_mouse_btn_t)(int button, int action, int mods);
typedef void (*fxnl_input_cursor_t)(double x, double y);

static fxnl_glfw_set_window_t p_glfw_set_window = NULL;
static fxnl_input_key_t p_input_key = NULL;
static fxnl_input_mouse_btn_t p_input_mouse_btn = NULL;
static fxnl_input_cursor_t p_input_cursor = NULL;

static int pfd[2];
static pthread_t log_thread;

static void write_log_line(const char *msg) {
    const char *log_path = getenv("FXNL_LOG_FILE");
    if (log_path && strlen(log_path) > 0) {
        FILE *fp = fopen(log_path, "a");
        if (fp) {
            fprintf(fp, "[NATIVE] %s\n", msg);
            fclose(fp);
        }
    }
    LOGI("%s", msg);
}

static void try_dlopen_rel(const char *base, const char *rel) {
    char path[768];
    snprintf(path, sizeof(path), "%s/%s", base, rel);
    if (access(path, F_OK) != 0) return;
    void *h = dlopen(path, RTLD_LAZY | RTLD_GLOBAL);
    char msg[896];
    if (h) {
        snprintf(msg, sizeof(msg), "dlopen %s OK", rel);
    } else {
        snprintf(msg, sizeof(msg), "dlopen %s FAIL: %s", rel, dlerror());
    }
    write_log_line(msg);
}

static void preload_jre_libs(const char *rt) {
    if (!rt || strlen(rt) == 0) return;
    const char *libs[] = {
        "lib/libjsig.so",
        "lib/server/libjsig.so",
        "lib/aarch64/libjsig.so",
        "lib/aarch64/server/libjsig.so",
        "lib/server/libjvm.so",
        "lib/aarch64/server/libjvm.so",
        "lib/libverify.so",
        "lib/libjava.so",
        "lib/libjimage.so",
        "lib/libzip.so",
        "lib/libnet.so",
        "lib/libnio.so",
        "lib/aarch64/libverify.so",
        "lib/aarch64/libjava.so",
        "lib/aarch64/libzip.so",
        "lib/aarch64/libnet.so",
        "lib/aarch64/libnio.so"
    };
    size_t count = sizeof(libs) / sizeof(libs[0]);
    for (size_t i = 0; i < count; i++) {
        try_dlopen_rel(rt, libs[i]);
    }
}

static void *stdout_log_thread(void *arg) {
    ssize_t rdsz;
    char buf[1024];
    const char *log_path = getenv("FXNL_LOG_FILE");
    FILE *fp = (log_path && strlen(log_path) > 0) ? fopen(log_path, "a") : NULL;
    while ((rdsz = read(pfd[0], buf, sizeof(buf) - 1)) > 0) {
        buf[rdsz] = 0;
        if (fp) {
            fprintf(fp, "[JVM] %s", buf);
            fflush(fp);
        }
        if (buf[rdsz - 1] == '\n') buf[rdsz - 1] = 0;
        __android_log_write(ANDROID_LOG_INFO, "FXNL_JVM", buf);
    }
    if (fp) fclose(fp);
    return NULL;
}

static void start_stdio_redirect(void) {
    setvbuf(stdout, 0, _IOLBF, 0);
    setvbuf(stderr, 0, _IONBF, 0);
    if (pipe(pfd) == 0) {
        dup2(pfd[1], 1);
        dup2(pfd[1], 2);
        pthread_create(&log_thread, NULL, stdout_log_thread, NULL);
        pthread_detach(log_thread);
    }
}

JNIEXPORT jboolean JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeInit(
    JNIEnv *env, jclass clazz, jstring runtimeDir, jstring rendererLib) {
    pthread_mutex_lock(&g_bridge_lock);
    start_stdio_redirect();

    const char *c_renderer = (*env)->GetStringUTFChars(env, rendererLib, NULL);
    const char *c_runtime = (*env)->GetStringUTFChars(env, runtimeDir, NULL);

    if (c_runtime != NULL) {
        snprintf(g_runtime_dir, sizeof(g_runtime_dir), "%s", c_runtime);
    }
    LOGI("Initializing FXNL Native Bridge. Runtime=%s Renderer=%s", g_runtime_dir, c_renderer);

    if (c_renderer != NULL && strlen(c_renderer) > 0) {
        if (g_renderer_handle != NULL) {
            dlclose(g_renderer_handle);
            g_renderer_handle = NULL;
        }
        g_renderer_handle = dlopen(c_renderer, RTLD_LAZY | RTLD_GLOBAL);
        if (!g_renderer_handle) {
            LOGE("Failed to dlopen renderer %s: %s", c_renderer, dlerror());
            (*env)->ReleaseStringUTFChars(env, rendererLib, c_renderer);
            (*env)->ReleaseStringUTFChars(env, runtimeDir, c_runtime);
            pthread_mutex_unlock(&g_bridge_lock);
            return JNI_FALSE;
        }
        LOGI("Loaded renderer library: %s", c_renderer);
    }

    dlopen("libopenal.so", RTLD_LAZY | RTLD_GLOBAL);
    dlopen("libSDL3.so", RTLD_LAZY | RTLD_GLOBAL);
    dlopen("libglfw.so", RTLD_LAZY | RTLD_GLOBAL);

    g_glfw_handle = dlopen("libmojoexec.so", RTLD_LAZY | RTLD_GLOBAL);
    if (!g_glfw_handle) {
        g_glfw_handle = dlopen("libpojavexec.so", RTLD_LAZY | RTLD_GLOBAL);
    }
    if (!g_glfw_handle) {
        g_glfw_handle = dlopen("libglfw.so", RTLD_LAZY | RTLD_GLOBAL);
    }
    if (g_glfw_handle) {
        p_glfw_set_window = (fxnl_glfw_set_window_t) dlsym(g_glfw_handle, "pojav_set_window");
        if (!p_glfw_set_window) {
            p_glfw_set_window = (fxnl_glfw_set_window_t) dlsym(g_glfw_handle, "mojo_set_window");
        }
        p_input_key = (fxnl_input_key_t) dlsym(g_glfw_handle, "CallbackBridge_nativeSendKey");
        p_input_mouse_btn = (fxnl_input_mouse_btn_t) dlsym(g_glfw_handle, "CallbackBridge_nativeSendMouseButton");
        p_input_cursor = (fxnl_input_cursor_t) dlsym(g_glfw_handle, "CallbackBridge_nativeSendCursorPos");
    }

    preload_jre_libs(g_runtime_dir);

    (*env)->ReleaseStringUTFChars(env, rendererLib, c_renderer);
    (*env)->ReleaseStringUTFChars(env, runtimeDir, c_runtime);
    pthread_mutex_unlock(&g_bridge_lock);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSetEnv(
    JNIEnv *env, jclass clazz, jstring key, jstring value) {
    const char *c_key = (*env)->GetStringUTFChars(env, key, NULL);
    const char *c_val = (*env)->GetStringUTFChars(env, value, NULL);
    if (c_key && c_val) {
        setenv(c_key, c_val, 1);
    }
    if (c_key) (*env)->ReleaseStringUTFChars(env, key, c_key);
    if (c_val) (*env)->ReleaseStringUTFChars(env, value, c_val);
}

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSetSurface(
    JNIEnv *env, jclass clazz, jobject surface, jint width, jint height) {
    pthread_mutex_lock(&g_bridge_lock);
    if (g_window != NULL) {
        ANativeWindow_release(g_window);
        g_window = NULL;
    }
    if (surface != NULL) {
        g_window = ANativeWindow_fromSurface(env, surface);
        g_window_width = width;
        g_window_height = height;
        LOGI("ANativeWindow bound: %dx%d", width, height);
        if (p_glfw_set_window) {
            p_glfw_set_window(g_window, width, height);
        }
    }
    pthread_mutex_unlock(&g_bridge_lock);
}

JNIEXPORT jint JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeLaunchJvm(
    JNIEnv *env, jclass clazz, jstring libJliPath, jobjectArray args, jstring workDir) {
    const char *c_jli = (*env)->GetStringUTFChars(env, libJliPath, NULL);
    const char *c_workdir = (*env)->GetStringUTFChars(env, workDir, NULL);

    if (c_workdir && strlen(c_workdir) > 0) {
        if (chdir(c_workdir) != 0) {
            LOGE("Failed to chdir to %s", c_workdir);
        }
    }

    void *jli_handle = dlopen(c_jli, RTLD_LAZY | RTLD_GLOBAL);
    if (!jli_handle) {
        write_log_line(dlerror());
        (*env)->ReleaseStringUTFChars(env, libJliPath, c_jli);
        (*env)->ReleaseStringUTFChars(env, workDir, c_workdir);
        return -101;
    }

    JLI_Launch_func jli_launch = (JLI_Launch_func) dlsym(jli_handle, "JLI_Launch");
    if (!jli_launch) {
        write_log_line("dlsym(JLI_Launch) failed");
        dlclose(jli_handle);
        (*env)->ReleaseStringUTFChars(env, libJliPath, c_jli);
        (*env)->ReleaseStringUTFChars(env, workDir, c_workdir);
        return -102;
    }

    jsize argc = (*env)->GetArrayLength(env, args);
    char **argv = (char **) calloc((size_t) argc + 1, sizeof(char *));
    for (jsize i = 0; i < argc; i++) {
        jstring jstr = (jstring) (*env)->GetObjectArrayElement(env, args, i);
        const char *utf = (*env)->GetStringUTFChars(env, jstr, NULL);
        argv[i] = strdup(utf);
        (*env)->ReleaseStringUTFChars(env, jstr, utf);
        (*env)->DeleteLocalRef(env, jstr);
    }
    argv[argc] = NULL;

    write_log_line("Calling JLI_Launch...");
    int rc = jli_launch(
        argc, argv,
        0, NULL,
        0, NULL,
        "1.0.0",
        "1.0",
        "java",
        "FXNL-Launcher",
        JNI_FALSE,
        JNI_FALSE,
        JNI_FALSE,
        0
    );

    char rc_msg[64];
    snprintf(rc_msg, sizeof(rc_msg), "JLI_Launch returned rc=%d", rc);
    write_log_line(rc_msg);

    for (jsize i = 0; i < argc; i++) {
        free(argv[i]);
    }
    free(argv);
    (*env)->ReleaseStringUTFChars(env, libJliPath, c_jli);
    (*env)->ReleaseStringUTFChars(env, workDir, c_workdir);
    return rc;
}

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSendKey(
    JNIEnv *env, jclass clazz, jint keyCode, jchar keyChar, jboolean isDown, jint mods) {
    if (p_input_key) {
        p_input_key(keyCode, (int) keyChar, isDown ? 1 : 0, mods);
    }
}

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSendMouseButton(
    JNIEnv *env, jclass clazz, jint button, jboolean isDown) {
    if (p_input_mouse_btn) {
        p_input_mouse_btn(button, isDown ? 1 : 0, 0);
    }
}

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeSendCursorPos(
    JNIEnv *env, jclass clazz, jdouble x, jdouble y) {
    if (p_input_cursor) {
        p_input_cursor(x, y);
    }
}

JNIEXPORT void JNICALL
Java_com_fxnl_launcher_nativebridge_NativeEngine_nativeShutdown(
    JNIEnv *env, jclass clazz) {
    pthread_mutex_lock(&g_bridge_lock);
    if (g_window) {
        ANativeWindow_release(g_window);
        g_window = NULL;
    }
    if (g_renderer_handle) {
        dlclose(g_renderer_handle);
        g_renderer_handle = NULL;
    }
    if (g_glfw_handle) {
        dlclose(g_glfw_handle);
        g_glfw_handle = NULL;
    }
    pthread_mutex_unlock(&g_bridge_lock);
}
