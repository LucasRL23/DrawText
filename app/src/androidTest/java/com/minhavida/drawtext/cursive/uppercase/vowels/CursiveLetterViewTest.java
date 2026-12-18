package com.minhavida.drawtext.cursive.uppercase.vowels;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.MotionEvent;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class CursiveLetterViewTest {
    private CursiveLetterView newView(int width, int height) {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        CursiveLetterView view = new CursiveLetterView(context, null);
        view.layout(0, 0, width, height);
        return view;
    }

    private void touch(CursiveLetterView view, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(0, 1, action, x, y, 0);
        view.onTouchEvent(event);
        event.recycle();
    }

    @Test
    public void drawingSurvivesResizeAndScreenRecreation() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            CursiveLetterView original = newView(640, 720);
            touch(original, MotionEvent.ACTION_DOWN, 100, 200);
            touch(original, MotionEvent.ACTION_MOVE, 180, 300);
            touch(original, MotionEvent.ACTION_UP, 220, 400);
            float[] saved = original.getDrawingPoints();
            assertTrue(saved.length > 0);
            original.layout(0, 0, 960, 1080);
            assertArrayEquals(saved, original.getDrawingPoints(), 0f);
            CursiveLetterView recreated = newView(320, 360);
            recreated.restoreDrawing(saved);
            assertArrayEquals(saved, recreated.getDrawingPoints(), 0f);
        });
    }

    @Test
    public void cursorMovesOnceThenLeavesOnlyTheGuideAndUserInk() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
            long[] time = {0L};
            CursiveLetterView view = new CursiveLetterView(context, null) {
                @Override public long getDrawingTime() { return time[0]; }
            };
            view.layout(0, 0, 320, 360);
            Bitmap baseline = Bitmap.createBitmap(320, 360, Bitmap.Config.ARGB_8888);
            Bitmap first = Bitmap.createBitmap(320, 360, Bitmap.Config.ARGB_8888);
            Bitmap frame = Bitmap.createBitmap(320, 360, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(frame);
            try {
                for (char letter : "AEIOU".toCharArray()) {
                    view.setLetter(letter);
                    touch(view, MotionEvent.ACTION_DOWN, 50, 320);
                    touch(view, MotionEvent.ACTION_UP, 270, 320);
                    float[] input = view.getModelPixels(28);
                    assertNotNull(input);
                    view.draw(new Canvas(baseline));

                    view.showTracing();
                    view.draw(new Canvas(first));
                    assertFalse("Missing cursor on " + letter, baseline.sameAs(first));
                    time[0] += 1500L;
                    view.draw(canvas);
                    assertFalse("Cursor did not move on " + letter, first.sameAs(frame));
                    assertFalse("Missing trace on " + letter, baseline.sameAs(frame));
                    assertArrayEquals(input, view.getModelPixels(28), 0f);
                    time[0] += 5000L;
                    view.draw(canvas);
                    assertTrue("Trace left behind on " + letter, baseline.sameAs(frame));
                    time[0] += 1000L;
                    view.draw(canvas);
                    assertTrue("Unexpected replay on " + letter, baseline.sameAs(frame));
                    assertArrayEquals(input, view.getModelPixels(28), 0f);
                }
            } finally {
                baseline.recycle();
                first.recycle();
                frame.recycle();
            }
        });
    }

    @Test
    public void touchStopsReplayAndHiddenGuideDisablesIt() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            CursiveLetterView view = newView(320, 360);
            Bitmap baseline = Bitmap.createBitmap(320, 360, Bitmap.Config.ARGB_8888);
            Bitmap frame = Bitmap.createBitmap(320, 360, Bitmap.Config.ARGB_8888);
            try {
                view.draw(new Canvas(baseline));
                view.showTracing();
                view.draw(new Canvas(frame));
                assertNull(view.getModelPixels(28));
                touch(view, MotionEvent.ACTION_DOWN, 50, 320);
                view.draw(new Canvas(frame));
                assertTrue(baseline.sameAs(frame));
                view.clearDrawing();
                view.setGuideOpacity(0f);
                view.draw(new Canvas(baseline));
                view.showTracing();
                view.draw(new Canvas(frame));
                assertTrue(baseline.sameAs(frame));
            } finally {
                baseline.recycle();
                frame.recycle();
            }
        });
    }

    @Test
    public void clearingDuringDemonstrationRemovesInk() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            CursiveLetterView view = newView(320, 360);
            touch(view, MotionEvent.ACTION_DOWN, 70, 280);
            touch(view, MotionEvent.ACTION_UP, 130, 150);
            view.showTracing();
            view.clearDrawing();
            assertEquals(0, view.getDrawingPoints().length);
        });
    }
}
