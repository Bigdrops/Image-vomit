package com.imagevomit.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * Custom view for drawing crop lines with draggable handles.
 * All coordinates are relative to this view's own measured bounds.
 */
public class CropOverlayView extends View {

    private static final int LINE_START_COLOR = Color.parseColor("#00F5D4");
    private static final int LINE_END_COLOR = Color.parseColor("#F72585");
    private static final int HANDLE_COLOR = Color.WHITE;
    private static final int HANDLE_SIZE_DP = 24;
    private static final int HANDLE_TOUCH_TARGET_DP = 48;
    private static final int MIN_LINE_GAP_DP = 80;
    private static final int NUDGE_STEP_DP = 8;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int startY;
    private int endY;

    private boolean draggingStart = false;
    private boolean draggingEnd = false;

    private int viewWidth;
    private int viewHeight;

    private float density;
    private int nudgeStepPx;
    private int minLineGapPx;
    private int handleRadiusPx;
    private int touchTargetRadiusPx;

    public CropOverlayView(Context context) {
        this(context, null);
    }

    public CropOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        nudgeStepPx = (int) (NUDGE_STEP_DP * density);
        minLineGapPx = (int) (MIN_LINE_GAP_DP * density);
        handleRadiusPx = (int) (HANDLE_SIZE_DP * density / 2);
        touchTargetRadiusPx = (int) (HANDLE_TOUCH_TARGET_DP * density / 2);

        linePaint.setStrokeWidth(3 * density);
        handlePaint.setStyle(Paint.Style.FILL);

        // Defaults until onSizeChanged fires
        startY = 0;
        endY = 0;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewWidth = w;
        viewHeight = h;

        // Position start line at 10% from top, end line at 90% from top
        startY = (int) (h * 0.1f);
        endY = (int) (h * 0.9f);

        // Enforce minimum gap
        if (endY - startY < minLineGapPx) {
            endY = startY + minLineGapPx;
        }
        // Clamp to view bounds
        clampPositions();
    }

    private void clampPositions() {
        if (startY < 0) startY = 0;
        if (endY > viewHeight) endY = viewHeight;
        if (endY - startY < minLineGapPx) {
            if (startY + minLineGapPx <= viewHeight) {
                endY = startY + minLineGapPx;
            } else {
                startY = viewHeight - minLineGapPx;
                endY = viewHeight;
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (viewWidth == 0 || viewHeight == 0) return;

        int handleX = viewWidth - handleRadiusPx - (int) (8 * density);

        // Draw start line
        linePaint.setColor(LINE_START_COLOR);
        canvas.drawLine(0, startY, viewWidth, startY, linePaint);
        handlePaint.setColor(HANDLE_COLOR);
        canvas.drawCircle(handleX, startY, handleRadiusPx, handlePaint);

        // Draw end line
        linePaint.setColor(LINE_END_COLOR);
        canvas.drawLine(0, endY, viewWidth, endY, linePaint);
        handlePaint.setColor(HANDLE_COLOR);
        canvas.drawCircle(handleX, endY, handleRadiusPx, handlePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (viewWidth == 0 || viewHeight == 0) return super.onTouchEvent(event);

        int action = event.getAction();
        int touchX = (int) event.getX();
        int touchY = (int) event.getY();
        int handleX = viewWidth - handleRadiusPx - (int) (8 * density);

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                // Check start handle - use full 48dp touch target around the line
                if (Math.abs(touchY - startY) <= touchTargetRadiusPx) {
                    // Allow touch anywhere on the line horizontally, or near the handle
                    draggingStart = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                // Check end handle
                if (Math.abs(touchY - endY) <= touchTargetRadiusPx) {
                    draggingEnd = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                break;

            case MotionEvent.ACTION_MOVE:
                if (draggingStart) {
                    startY = Math.max(0, Math.min(touchY, endY - minLineGapPx));
                    invalidate();
                    return true;
                } else if (draggingEnd) {
                    endY = Math.max(startY + minLineGapPx, Math.min(touchY, viewHeight));
                    invalidate();
                    return true;
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (draggingStart || draggingEnd) {
                    draggingStart = false;
                    draggingEnd = false;
                    getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
                }
                break;
        }
        return super.onTouchEvent(event);
    }

    /**
     * Get start line Y position relative to this view's top edge.
     */
    public int getStartY() {
        return startY;
    }

    /**
     * Get end line Y position relative to this view's top edge.
     */
    public int getEndY() {
        return endY;
    }

    /**
     * Nudge start line up by 8dp.
     */
    public void nudgeStartUp() {
        startY = Math.max(0, startY - nudgeStepPx);
        if (endY - startY < minLineGapPx) {
            startY = endY - minLineGapPx;
        }
        invalidate();
    }

    /**
     * Nudge start line down by 8dp.
     */
    public void nudgeStartDown() {
        startY = Math.min(endY - minLineGapPx, startY + nudgeStepPx);
        startY = Math.max(0, startY);
        invalidate();
    }

    /**
     * Nudge end line up by 8dp.
     */
    public void nudgeEndUp() {
        endY = Math.max(startY + minLineGapPx, endY - nudgeStepPx);
        endY = Math.min(viewHeight, endY);
        invalidate();
    }

    /**
     * Nudge end line down by 8dp.
     */
    public void nudgeEndDown() {
        endY = Math.min(viewHeight, endY + nudgeStepPx);
        if (endY - startY < minLineGapPx) {
            endY = startY + minLineGapPx;
        }
        invalidate();
    }
}
