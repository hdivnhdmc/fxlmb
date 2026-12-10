#!/usr/bin/env bash
set -euo pipefail

# Reproducible external build/fetch script for FXNL Launcher ARM64 native dependencies.
# Run on a Linux/macOS host with Android NDK r26b+ or GitHub CLI before assembling the release APK.

JNI_LIBS_DIR="app/src/main/jniLibs/arm64-v8a"
mkdir -p "$JNI_LIBS_DIR"

echo "=== FXNL Launcher Native Dependency Setup (arm64-v8a) ==="
echo "1. OpenJDK ARM64 Runtimes (Java 8, 17, 21) are downloaded at runtime or bundled from:"
echo "   https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases"
echo "2. OpenGL/Vulkan Renderers (LGPL-3.0 / MIT):"
echo "   - Holy GL4ES (libgl4es_114.so): https://github.com/PojavLauncherTeam/gl4es"
echo "   - LTW (libltw.so): https://github.com/MojoLauncher/LTW"
echo "   - LWJGL3 Android GLFW stub (libpojavexec.so, liblwjgl_opengl.so): https://github.com/PojavLauncherTeam/lwjgl3"
echo "   - OpenAL-Soft (libopenal.so): https://github.com/kcat/openal-soft"
echo ""
echo "Place compiled arm64-v8a .so files into: $JNI_LIBS_DIR"
echo "Then build the APK via: ./gradlew assembleDebug"
