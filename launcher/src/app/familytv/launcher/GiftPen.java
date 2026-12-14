package app.familytv.launcher;

/** Drawing calls shared by the TV canvas and the still renderer, so the screenshots are the same scene. */
interface GiftPen {
    void save();
    void restore();
    void clipCircle(float cx, float cy, float r);
    void rotate(float deg, float cx, float cy);
    void scale(float s, float cx, float cy);
    void circle(float cx, float cy, float r, int argb);
    void oval(float l, float t, float r, float b, int argb);
    void roundRect(float l, float t, float r, float b, float rad, int argb);
    void rect(float l, float t, float r, float b, int argb);
    void wedge(float cx, float cy, float radius, float startDeg, float sweep, int argb);
    void ring(float cx, float cy, float radius, float stroke, int argb);
    void arc(float cx, float cy, float radius, float startDeg, float sweep, float stroke, int argb);
    void line(float x1, float y1, float x2, float y2, float stroke, int argb);
    void polygon(float[] xy, int argb);
    /** Soft highlight and shade clipped to the disc, so the wheel reads as a solid. */
    void gloss(float cx, float cy, float r);
    void text(String s, float x, float y, float size, int argb, boolean center);
    float textWidth(String s, float size);
}
