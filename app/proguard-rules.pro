-keep class com.fxnl.launcher.nativebridge.** { *; }
-keep class com.fxnl.launcher.auth.** { *; }
-keep class com.fxnl.launcher.minecraft.** { *; }
-keep class com.fxnl.launcher.instances.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
