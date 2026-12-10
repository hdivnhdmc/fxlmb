package com.fxnl.launcher.controls;

public class ControlButton {
    public String id;
    public String label;
    public int keyCode; // GLFW keycode or -1/-2 for mouse left/right
    public float xPercent;
    public float yPercent;
    public float sizeDp = 56f;
    public float opacity = 0.75f;
    public boolean isJoystick = false;

    public ControlButton(String id, String label, int keyCode, float xPercent, float yPercent, float sizeDp) {
        this.id = id;
        this.label = label;
        this.keyCode = keyCode;
        this.xPercent = xPercent;
        this.yPercent = yPercent;
        this.sizeDp = sizeDp;
    }
}
