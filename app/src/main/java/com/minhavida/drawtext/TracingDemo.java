package com.minhavida.drawtext;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.view.View;
import androidx.core.graphics.PathParser;

/** One pass over ordered pen strokes. Only the host view's display canvas is used. */
public final class TracingDemo {
    private static final float UNITS_PER_MS = 0.18f;
    private static final long START_PAUSE_MS = 350L;
    private static final long STROKE_PAUSE_MS = 260L;
    private final View host;
    private final PathMeasure[] measures;
    private final float scale;
    private final Paint inkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // The pointer's hot spot is the tip at (0, 0).
    private final Path cursor = PathParser.createPathFromPathData(
            "M0,0 L0,26 L7,19 L12,30 L18,27 L13,17 L23,17 Z");
    private final Paint cursorFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cursorOutline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path trace = new Path();
    private final float[] position = new float[2];
    private boolean tracing;
    private long traceStart;

    public TracingDemo(View host, PathMeasure[] measures, float viewportHeight) {
        this.host = host;
        this.measures = measures;
        // Use the same relative speed and pointer size as the 360-unit cursive guides.
        scale = viewportHeight / 360f;
        cursorFill.setColor(Color.rgb(36, 28, 52));
        cursorOutline.setColor(Color.WHITE);
        cursorOutline.setStyle(Paint.Style.STROKE);
        cursorOutline.setStrokeJoin(Paint.Join.ROUND);
        cursorOutline.setStrokeWidth(3.5f);
        inkPaint.setColor(Color.rgb(89, 53, 158));
        inkPaint.setStyle(Paint.Style.STROKE);
        inkPaint.setStrokeWidth(6f * scale);
        inkPaint.setStrokeCap(Paint.Cap.ROUND);
        inkPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void start() {
        traceStart = -1L;
        tracing = true;
        host.invalidate();
    }

    public void stop() {
        if (!tracing) return;
        tracing = false;
        host.invalidate();
    }

    public void draw(Canvas canvas) {
        if (!tracing) return;
        // Start on the first visible frame, after the exercise has loaded.
        long now = host.getDrawingTime();
        if (traceStart < 0) traceStart = now;
        long elapsed = Math.max(0L, now - traceStart - START_PAUSE_MS);
        trace.rewind();
        for (PathMeasure stroke : measures) {
            float length = stroke.getLength();
            long duration = Math.round(length / (UNITS_PER_MS * scale));
            // Keep the tip still briefly before lifting it to start the next stroke.
            if (elapsed < duration + STROKE_PAUSE_MS) {
                float distance = Math.min(length, elapsed * UNITS_PER_MS * scale);
                stroke.getSegment(0, distance, trace, true);
                stroke.getPosTan(distance, position, null);
                canvas.drawPath(trace, inkPaint);
                canvas.save();
                canvas.translate(position[0], position[1]);
                canvas.scale(scale, scale);
                canvas.drawPath(cursor, cursorOutline);
                canvas.drawPath(cursor, cursorFill);
                canvas.restore();
                host.postInvalidateOnAnimation();
                return;
            }
            stroke.getSegment(0, length, trace, true);
            elapsed -= duration + STROKE_PAUSE_MS;
        }
        tracing = false;
    }
}
