package com.fxnl.launcher.instances;

public class InstanceConfig {
    public String id;
    public String name;
    public String mcVersion;
    public int javaVersion = 17;
    public String modloader = "vanilla"; // vanilla, forge, fabric
    public String modloaderVersion = "";
    public String rendererId = "gl4es";
    public int ramMb = 2048;
    public String jvmArgs = "-XX:+UseG1GC";
    public long lastPlayedMs = 0L;
}
