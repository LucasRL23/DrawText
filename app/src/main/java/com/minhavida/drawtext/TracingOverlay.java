package com.minhavida.drawtext;

import android.content.Context;
import android.content.res.XmlResourceParser;
import android.graphics.Canvas;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import androidx.core.graphics.PathParser;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import java.io.IOException;
import java.util.ArrayList;

/** Display-only layer above CanvasView so the pointer never enters its drawing cache. */
public class TracingOverlay extends View {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";
    private ImageView guide;
    private float viewportWidth;
    private float viewportHeight;
    private TracingDemo demo;

    public TracingOverlay(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void bind(ImageView guide, int drawableId) {
        this.guide = guide;
        // AAPT compiles the inline vector of each animated-vector to its own resource.
        // Use the static layer alone, without running the old animation underneath.
        try (XmlResourceParser xml = getResources().getXml(drawableId)) {
            readRoot(xml);
            int vectorId = xml.getAttributeResourceValue(ANDROID, "drawable", drawableId);
            guide.setImageResource(vectorId);
            loadStrokes(vectorId);
        } catch (IOException | XmlPullParserException error) {
            throw new IllegalStateException("Cannot load the exercise guide", error);
        }
    }

    private static void readRoot(XmlResourceParser xml) throws IOException, XmlPullParserException {
        while (xml.next() != XmlPullParser.START_TAG) {
            if (xml.getEventType() == XmlPullParser.END_DOCUMENT) {
                throw new XmlPullParserException("Empty exercise drawable");
            }
        }
    }

    private void loadStrokes(int vectorId) throws IOException, XmlPullParserException {
        ArrayList<PathMeasure> strokes = new ArrayList<>();
        try (XmlResourceParser xml = getResources().getXml(vectorId)) {
            readRoot(xml);
            viewportWidth = xml.getAttributeFloatValue(ANDROID, "viewportWidth", 0f);
            viewportHeight = xml.getAttributeFloatValue(ANDROID, "viewportHeight", 0f);
            while (xml.next() != XmlPullParser.END_DOCUMENT) {
                if (xml.getEventType() != XmlPullParser.START_TAG || !"path".equals(xml.getName())) continue;
                // Skip the background and duplicate, initially hidden animation strokes.
                if (xml.getAttributeFloatValue(ANDROID, "strokeWidth", 0f) <= 0f
                        || xml.getAttributeFloatValue(ANDROID, "trimPathEnd", 1f) == 0f) continue;
                String data = xml.getAttributeValue(ANDROID, "pathData");
                strokes.add(new PathMeasure(PathParser.createPathFromPathData(data), false));
            }
        }
        if (strokes.isEmpty() || viewportWidth <= 0 || viewportHeight <= 0) {
            throw new IllegalStateException("Invalid exercise guide: " + getResources().getResourceName(vectorId));
        }
        demo = new TracingDemo(this, strokes.toArray(new PathMeasure[0]), viewportHeight);
    }

    public void start() {
        if (guide.getAlpha() > 0f) demo.start();
    }

    public void stop() {
        if (demo != null) demo.stop();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (demo == null || guide.getAlpha() == 0f) return;
        // Match ImageView's scaling and centering, including rounding at each screen density.
        Rect bounds = guide.getDrawable().getBounds();
        canvas.save();
        canvas.concat(guide.getImageMatrix());
        canvas.scale(bounds.width() / viewportWidth, bounds.height() / viewportHeight);
        demo.draw(canvas);
        canvas.restore();
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }
}
