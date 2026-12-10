package com.fxnl.launcher.controls;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import com.fxnl.launcher.nativebridge.NativeEngine;
import java.util.HashMap;
import java.util.Map;

public class TouchControlOverlayView extends View {
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private ControlLayout layout;
    private boolean editMode = false;
    private ControlButton draggingButton = null;
    private final Map<Integer, ControlButton> activePointers = new HashMap<>();
    private float lastLookX = 0f, lastLookY = 0f;
    private int lookPointerId = -1;

    public TouchControlOverlayView(Context context) {
        super(context);
        init(context);
    }

    public TouchControlOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        layout = TouchControlManager.getInstance(context).getLayout();
        bgPaint.setColor(Color.argb(110, 18, 22, 20));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);
        borderPaint.setColor(Color.parseColor("#10B981"));
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(28f);
    }

    public void setEditMode(boolean editMode) {
        this.editMode = editMode;
        invalidate();
    }

    public void reloadLayout() {
        layout = TouchControlManager.getInstance(getContext()).getLayout();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (layout == null) return;
        float density = getResources().getDisplayMetrics().density;
        int w = getWidth();
        int h = getHeight();

        for (ControlButton btn : layout.buttons) {
            float cx = btn.xPercent * w;
            float cy = btn.yPercent * h;
            float radius = (btn.sizeDp * density) / 2f;

            bgPaint.setAlpha((int) (btn.opacity * 180));
            borderPaint.setAlpha((int) (btn.opacity * 255));
            canvas.drawCircle(cx, cy, radius, bgPaint);
            canvas.drawCircle(cx, cy, radius, borderPaint);
            canvas.drawText(btn.label, cx, cy + 10f, textPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (layout == null) return false;
        int action = event.getActionMasked();
        int idx = event.getActionIndex();
        int pointerId = event.getPointerId(idx);
        float x = event.getX(idx);
        float y = event.getY(idx);

        if (editMode) {
            if (action == MotionEvent.ACTION_DOWN) {
                draggingButton = findButtonAt(x, y);
            } else if (action == MotionEvent.ACTION_MOVE && draggingButton != null) {
                draggingButton.xPercent = Math.max(0.05f, Math.min(0.95f, x / Math.max(1, getWidth())));
                draggingButton.yPercent = Math.max(0.05f, Math.min(0.95f, y / Math.max(1, getHeight())));
                invalidate();
            } else if (action == MotionEvent.ACTION_UP) {
                if (draggingButton != null) {
                    TouchControlManager.getInstance(getContext()).save();
                    draggingButton = null;
                }
            }
            return true;
        }

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                ControlButton hit = findButtonAt(x, y);
                if (hit != null) {
                    activePointers.put(pointerId, hit);
                    dispatchButtonState(hit, true);
                } else if (lookPointerId == -1) {
                    lookPointerId = pointerId;
                    lastLookX = x;
                    lastLookY = y;
                }
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                for (int i = 0; i < event.getPointerCount(); i++) {
                    int pid = event.getPointerId(i);
                    if (pid == lookPointerId) {
                        float nx = event.getX(i);
                        float ny = event.getY(i);
                        float dx = (nx - lastLookX) * layout.touchSensitivity;
                        float dy = (ny - lastLookY) * layout.touchSensitivity;
                        lastLookX = nx;
                        lastLookY = ny;
                        NativeEngine.nativeSendCursorPos(dx, dy);
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL: {
                ControlButton released = activePointers.remove(pointerId);
                if (released != null) {
                    dispatchButtonState(released, false);
                }
                if (pointerId == lookPointerId) {
                    lookPointerId = -1;
                }
                return true;
            }
        }
        return super.onTouchEvent(event);
    }

    private ControlButton findButtonAt(float x, float y) {
        float density = getResources().getDisplayMetrics().density;
        int w = getWidth();
        int h = getHeight();
        for (ControlButton btn : layout.buttons) {
            float cx = btn.xPercent * w;
            float cy = btn.yPercent * h;
            float r = (btn.sizeDp * density) / 2f;
            if (Math.hypot(x - cx, y - cy) <= r) {
                return btn;
            }
        }
        return null;
    }

    private void dispatchButtonState(ControlButton btn, boolean down) {
        if (btn.isJoystick) {
            NativeEngine.nativeSendKey(87, 'w', down, 0); // Forward movement
        } else if (btn.keyCode < 0) {
            NativeEngine.nativeSendMouseButton(btn.keyCode == -1 ? 0 : 1, down);
        } else {
            NativeEngine.nativeSendKey(btn.keyCode, (char) 0, down, 0);
        }
    }
}
