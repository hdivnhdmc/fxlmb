LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := fxnl_bridge
LOCAL_SRC_FILES := fxnl_bridge.c
LOCAL_LDLIBS := -llog -landroid -lEGL -lGLESv2 -ldl
include $(BUILD_SHARED_LIBRARY)
