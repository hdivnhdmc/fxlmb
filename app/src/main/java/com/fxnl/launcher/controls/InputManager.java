package com.fxnl.launcher.controls;

import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import com.fxnl.launcher.nativebridge.NativeEngine;

public class InputManager {
    public static boolean handleKeyEvent(int keyCode, KeyEvent event) {
        boolean isDown = event.getAction() == KeyEvent.ACTION_DOWN;
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            return false;
        }
        char ch = (char) event.getUnicodeChar();
        int glfwKey = mapAndroidKeyToGlfw(keyCode);
        NativeEngine.nativeSendKey(glfwKey, ch, isDown, 0);
        return true;
    }

    public static boolean handleGenericMotionEvent(MotionEvent event) {
        if ((event.getSource() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) {
            if (event.getAction() == MotionEvent.ACTION_HOVER_MOVE || event.getAction() == MotionEvent.ACTION_MOVE) {
                NativeEngine.nativeSendCursorPos(event.getX(), event.getY());
                return true;
            } else if (event.getAction() == MotionEvent.ACTION_BUTTON_PRESS) {
                NativeEngine.nativeSendMouseButton(0, true);
                return true;
            } else if (event.getAction() == MotionEvent.ACTION_BUTTON_RELEASE) {
                NativeEngine.nativeSendMouseButton(0, false);
                return true;
            }
        }
        if ((event.getSource() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) {
            float axisY = event.getAxisValue(MotionEvent.AXIS_Y);
            NativeEngine.nativeSendKey(87, 'w', axisY < -0.35f, 0);
            NativeEngine.nativeSendKey(83, 's', axisY > 0.35f, 0);
            return true;
        }
        return false;
    }

    private static int mapAndroidKeyToGlfw(int keyCode) {
        if (keyCode >= KeyEvent.KEYCODE_A && keyCode <= KeyEvent.KEYCODE_Z) {
            return 65 + (keyCode - KeyEvent.KEYCODE_A);
        }
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return 48 + (keyCode - KeyEvent.KEYCODE_0);
        }
        switch (keyCode) {
            case KeyEvent.KEYCODE_SPACE: return 32;
            case KeyEvent.KEYCODE_SHIFT_LEFT: return 340;
            case KeyEvent.KEYCODE_CTRL_LEFT: return 341;
            case KeyEvent.KEYCODE_ESCAPE: return 256;
            case KeyEvent.KEYCODE_ENTER: return 257;
            case KeyEvent.KEYCODE_TAB: return 258;
            default: return keyCode;
        }
    }
}
