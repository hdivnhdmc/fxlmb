package com.fxnl.launcher.controls;

import java.util.ArrayList;
import java.util.List;

public class ControlLayout {
    public String profileName = "Default";
    public float touchSensitivity = 1.0f;
    public List<ControlButton> buttons = new ArrayList<>();

    public static ControlLayout createDefault() {
        ControlLayout layout = new ControlLayout();
        ControlButton joy = new ControlButton("joystick", "MOVE", 0, 0.12f, 0.72f, 120f);
        joy.isJoystick = true;
        layout.buttons.add(joy);
        layout.buttons.add(new ControlButton("jump", "JUMP", 32, 0.86f, 0.76f, 64f));
        layout.buttons.add(new ControlButton("sneak", "SNEAK", 340, 0.76f, 0.80f, 54f));
        layout.buttons.add(new ControlButton("sprint", "SPRINT", 341, 0.12f, 0.45f, 52f));
        layout.buttons.add(new ControlButton("attack", "ATK", -1, 0.86f, 0.56f, 62f));
        layout.buttons.add(new ControlButton("use", "USE", -2, 0.74f, 0.58f, 58f));
        layout.buttons.add(new ControlButton("inv", "INV", 69, 0.50f, 0.86f, 48f));
        layout.buttons.add(new ControlButton("chat", "CHAT", 84, 0.90f, 0.14f, 48f));
        return layout;
    }
}
