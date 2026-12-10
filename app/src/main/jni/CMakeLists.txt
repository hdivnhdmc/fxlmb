cmake_minimum_required(VERSION 3.18.1)
project(fxnl_bridge C)

add_library(fxnl_bridge SHARED
    fxnl_bridge.c
)

find_library(log-lib log)
find_library(android-lib android)
find_library(egl-lib EGL)
find_library(gles2-lib GLESv2)

target_link_libraries(fxnl_bridge
    ${log-lib}
    ${android-lib}
    ${egl-lib}
    ${gles2-lib}
    dl
)
