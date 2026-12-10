# FXNL Launcher

**FXNL Launcher** is an Android Minecraft: Java Edition launcher written in Java (`com.fxnl.launcher`), developed by **Mohsen**, designed for **CodeAssist 3.51.2** and standard Android Gradle builds on **ARM64 (Android 8.0+)** with **Arabic (RTL)** as the default language and full **English** support.

## Architecture
- `app/`: `FXNLApplication`, `MainActivity` (14-section navigation), `WelcomeActivity`, `GameActivity` (landscape gameplay)
- `auth/`: Microsoft OAuth2 Device Code Flow -> Xbox Live -> XSTS -> Minecraft Services, `TokenStorage` (EncryptedSharedPreferences), `AccountManager`
- `minecraft/`: Official `version_manifest_v2.json` parser, `VersionInstaller` (client JAR, libraries, assets, SHA-1 verification), `GameLauncher`, `GameArguments`
- `runtime/`: Java 8 / 17 / 21 ARM64 runtime detection, download, extraction, and verification
- `graphics/`: Hardware-probed renderer selection (Holy GL4ES, LTW, ANGLE, Zink/Turnip/Freedreno) with automatic safe fallback
- `mods/`: Mod manager (`.jar` inspection of `fabric.mod.json` & `mods.toml`), Forge & Fabric installers, `.mrpack` / CurseForge ZIP `ModpackManager`, Resource & Shader pack managers
- `instances/`: Independent per-instance directories, RAM, JVM args, renderer, and modloader config
- `downloads/`: Multi-threaded `DownloadManager` with HTTP `Range` resume, speed/ETA, SHA-1/SHA-256 verification
- `controls/`: Multi-touch `TouchControlOverlayView` + layout editor + physical keyboard/mouse/gamepad `InputManager`
- `nativebridge/` & `jni/`: `fxnl_bridge.c` (`dlopen`, `JLI_Launch`, `ANativeWindow`, input forwarding)

## Building in CodeAssist 3.51.2
1. Extract `FXNL-Launcher.zip` into your CodeAssist projects directory.
2. Open the project in **CodeAssist 3.51.2**; CodeAssist reads `app/build.gradle` and resolves Maven dependencies (`appcompat`, `material`, `okhttp`, `gson`, `security-crypto`, `commons-compress`, `xz`).
3. If using CodeAssist's C/C++ NDK plugin, `app/src/main/jni/CMakeLists.txt` compiles `libfxnl_bridge.so`.
4. Bundle the prebuilt ARM64 native libraries (`libpojavexec.so`, `libgl4es_114.so`, `libltw.so`, `libopenal.so`) into `app/src/main/jniLibs/arm64-v8a/` using `scripts/build_native_deps.sh` on a build host before producing a release APK.
