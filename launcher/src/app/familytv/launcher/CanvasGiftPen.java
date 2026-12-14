package app.familytv.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Android canvas behind {@link GiftPen}. */
final class CanvasGiftPen implements GiftPen {
    Canvas canvas;
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF oval = new RectF();
    final Path path = new Path();
    Typeface face = Typeface.create("sans-serif-black", Typeface.BOLD);

    void bind(Canvas canvas) { this.canvas = canvas; }

    public void save() { canvas.save(); }
    public void restore() { canvas.restore(); }
    public void clipCircle(float cx, float cy, float r) { path.reset(); path.addCircle(cx, cy, r, Path.Direction.CW); canvas.clipPath(path); }
    public void rotate(float deg, float cx, float cy) { canvas.rotate(deg, cx, cy); }
    public void scale(float s, float cx, float cy) { canvas.scale(s, s, cx, cy); }

    public void circle(float cx, float cy, float r, int argb) { fill(); paint.setColor(argb); canvas.drawCircle(cx, cy, r, paint); }
    public void oval(float l, float t, float r, float b, int argb) { fill(); paint.setColor(argb); oval.set(l, t, r, b); canvas.drawOval(oval, paint); }
    public void roundRect(float l, float t, float r, float b, float rad, int argb) { fill(); paint.setColor(argb); canvas.drawRoundRect(l, t, r, b, rad, rad, paint); }
    public void rect(float l, float t, float r, float b, int argb) { fill(); paint.setColor(argb); canvas.drawRect(l, t, r, b, paint); }
    public void wedge(float cx, float cy, float radius, float startDeg, float sweep, int argb) {
        fill(); paint.setColor(argb); oval.set(cx - radius, cy - radius, cx + radius, cy + radius); canvas.drawArc(oval, startDeg, sweep, true, paint);
    }
    public void ring(float cx, float cy, float radius, float stroke, int argb) { stroke(stroke, argb); canvas.drawCircle(cx, cy, radius, paint); fill(); }
    public void arc(float cx, float cy, float radius, float startDeg, float sweep, float stroke, int argb) {
        stroke(stroke, argb); oval.set(cx - radius, cy - radius, cx + radius, cy + radius); canvas.drawArc(oval, startDeg, sweep, false, paint); fill();
    }
    public void line(float x1, float y1, float x2, float y2, float stroke, int argb) { stroke(stroke, argb); canvas.drawLine(x1, y1, x2, y2, paint); fill(); }
    public void polygon(float[] xy, int argb) {
        path.reset();
        for (int i = 0; i < xy.length; i += 2) { if (i == 0) path.moveTo(xy[i], xy[i + 1]); else path.lineTo(xy[i], xy[i + 1]); }
        path.close(); fill(); paint.setColor(argb); canvas.drawPath(path, paint);
    }
    public void gloss(float cx, float cy, float r) {
        canvas.save();
        path.reset(); path.addCircle(cx, cy, r, Path.Direction.CW); canvas.clipPath(path);
        paint.setShader(new RadialGradient(cx - r * 0.28f, cy - r * 0.34f, r, new int[]{0xAAFFFFFF, 0x00FFFFFF, 0x66000000}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, paint);
        paint.setShader(null);
        canvas.restore();
    }
    public void text(String s, float x, float y, float size, int argb, boolean center) {
        if (s == null) return;
        text.setTypeface(face); text.setTextSize(size); text.setColor(argb);
        text.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
        canvas.drawText(s, x, y - (text.ascent() + text.descent()) / 2f, text);
    }
    public float textWidth(String s, float size) { text.setTypeface(face); text.setTextSize(size); return text.measureText(s == null ? "" : s); }
    private void fill() { paint.setStyle(Paint.Style.FILL); }
    private void stroke(float w, int argb) { paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(w); paint.setStrokeCap(Paint.Cap.ROUND); paint.setColor(argb); }
}
