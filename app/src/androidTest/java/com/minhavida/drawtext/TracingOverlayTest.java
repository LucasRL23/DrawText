package com.minhavida.drawtext;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.widget.ImageView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class TracingOverlayTest {
    @Test
    public void everyDigitAndPrintLetterPlaysOnceAndRespectsHiddenGuide() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            long[] time = {0L};
            ImageView guide = new ImageView(context);
            TracingOverlay overlay = new TracingOverlay(context, null) {
                @Override public long getDrawingTime() { return time[0]; }
            };
            overlay.layout(0, 0, 240, 400);
            Bitmap blank = Bitmap.createBitmap(240, 400, Bitmap.Config.ARGB_8888);
            Bitmap start = Bitmap.createBitmap(240, 400, Bitmap.Config.ARGB_8888);
            Bitmap frame = Bitmap.createBitmap(240, 400, Bitmap.Config.ARGB_8888);
            try {
                for (char symbol : "0123456789abcdefghijklmnopqrstuvwxyz".toCharArray()) {
                    String name = (Character.isDigit(symbol) ? "dotted_number_" : "dotted_letter_print_") + symbol;
                    int id = context.getResources().getIdentifier(name, "drawable", context.getPackageName());
                    guide.setAlpha(1f);
                    overlay.bind(guide, id);
                    guide.layout(0, 0, 240, 400);
                    overlay.start();
                    start.eraseColor(Color.TRANSPARENT);
                    overlay.draw(new Canvas(start));
                    assertFalse("Missing cursor: " + name, blank.sameAs(start));
                    time[0] += 1200L;
                    overlay.draw(new Canvas(frame));
                    assertFalse("No movement: " + name, frame.sameAs(start));
                    assertFalse("Missing trace: " + name, frame.sameAs(blank));
                    time[0] += 7000L;
                    frame.eraseColor(Color.TRANSPARENT);
                    overlay.draw(new Canvas(frame));
                    assertTrue("Trace not erased: " + name, blank.sameAs(frame));
                    guide.setAlpha(0f);
                    overlay.start();
                    overlay.draw(new Canvas(frame));
                    assertTrue("Hidden guide replayed: " + name, blank.sameAs(frame));
                }
            } finally {
                blank.recycle();
                start.recycle();
                frame.recycle();
            }
        });
    }
}
