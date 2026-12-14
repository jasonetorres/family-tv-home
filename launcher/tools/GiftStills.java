package app.familytv.launcher;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/** Renders the gift show with the same GiftStage calls the TV uses. */
public final class GiftStills {
    public static void main(String[] args) throws Exception {
        File root = new File(args.length > 0 ? args[0] : ".");
        Font font = Font.createFont(Font.TRUETYPE_FONT, new File(root, "res/font/lilita_one.ttf"));
        double[] weight = {32, 28, 20, 20};
        String[] names = {"Player 1", "Player 2", "Player 3", "Player 4"};
        GiftOdds.Wheel wheel = GiftOdds.wheel(weight);
        float parked = wheel.rest(0, 0);

        GiftScene ready = base(names, weight, wheel, new int[]{2, 1, 0, 1});
        ready.phase = GiftScene.READY;
        ready.rotation = parked;
        ready.hubHot = true;
        ready.time = 1.6f;
        write(root, "wpa_holi_cabin.jpg", ready, font, new File(root, "../docs/screenshots/gift-spinner.jpg"));

        GiftScene trivia = base(names, weight, wheel, new int[]{1, 0, 0, 0});
        trivia.phase = GiftScene.TRIVIA;
        trivia.board = true;
        trivia.rotation = parked;
        trivia.landed = 0;
        trivia.wedge = 0;
        trivia.time = 2.2f;
        trivia.countdown = 14;
        trivia.focus = 1;
        trivia.question = "In the Southern Hemisphere, what season is Christmas?";
        trivia.choices = new String[]{"Winter", "Summer", "A season with no name", "Always snowy"};
        trivia.answer = 1;
        write(root, "wpa_xmas_night.jpg", trivia, font, new File(root, "../docs/screenshots/gift-trivia.jpg"));

        GiftScene reveal = base(names, weight, wheel, new int[]{3, 1, 1, 0});
        reveal.phase = GiftScene.GIFT;
        reveal.rotation = parked;
        reveal.landed = 0;
        reveal.wedge = 0;
        reveal.slam = 1;
        reveal.lid = 0.72f;
        reveal.burstAge = 0.42f;
        reveal.burstSeed = 4;
        reveal.time = 3f;
        write(root, "wpa_holi_cabin.jpg", reveal, font, new File(root, "../docs/screenshots/gift-reveal.jpg"));
        System.out.println("stills ok");
    }

    static GiftScene base(String[] names, double[] weight, GiftOdds.Wheel wheel, int[] gifts) {
        GiftScene s = new GiftScene();
        s.names = names;
        s.weight = weight;
        s.wheel = wheel;
        s.gifts = gifts;
        s.w = 1920;
        s.h = 1080;
        return s;
    }

    static void write(File root, String wall, GiftScene scene, Font font, File out) throws Exception {
        BufferedImage photo = ImageIO.read(new File(root, "res/drawable-nodpi/" + wall));
        BufferedImage img = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(photo, 0, 0, 1920, 1080, null);
        g.dispose();
        blur(img, 10);
        g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        GiftStage.paint(new AwtPen(g, font), scene);
        g.dispose();
        BufferedImage rgb = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_RGB);
        Graphics2D flat = rgb.createGraphics();
        flat.setColor(Color.BLACK);
        flat.fillRect(0, 0, 1920, 1080);
        flat.drawImage(img, 0, 0, null);
        flat.dispose();
        img = rgb;
        out.getParentFile().mkdirs();
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(0.9f);
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(ios);
            writer.write(null, new IIOImage(img, null, null), param);
        }
        writer.dispose();
    }

    static void blur(BufferedImage img, int radius) {
        int w = img.getWidth(), h = img.getHeight();
        int[] pix = img.getRGB(0, 0, w, h, null, 0, w);
        int[] tmp = new int[pix.length];
        box(pix, tmp, w, h, radius, true);
        box(tmp, pix, w, h, radius, false);
        img.setRGB(0, 0, w, h, pix, 0, w);
    }

    static void box(int[] in, int[] out, int w, int h, int r, boolean horizontal) {
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int a = 0, rr = 0, gg = 0, bb = 0, n = 0;
            for (int k = -r; k <= r; k++) {
                int xx = horizontal ? x + k : x, yy = horizontal ? y : y + k;
                if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
                int c = in[yy * w + xx];
                a += (c >>> 24) & 255; rr += (c >> 16) & 255; gg += (c >> 8) & 255; bb += c & 255; n++;
            }
            out[y * w + x] = ((a / n) << 24) | ((rr / n) << 16) | ((gg / n) << 8) | (bb / n);
        }
    }

    static final class AwtPen implements GiftPen {
        final Graphics2D g;
        final Font font;
        final java.util.ArrayDeque<java.awt.geom.AffineTransform> transforms = new java.util.ArrayDeque<>();
        final java.util.ArrayList<java.awt.Shape> clips = new java.util.ArrayList<>();
        AwtPen(Graphics2D g, Font font) { this.g = g; this.font = font; }
        public void save() { transforms.push(new java.awt.geom.AffineTransform(g.getTransform())); clips.add(g.getClip()); }
        public void restore() { g.setTransform(transforms.pop()); g.setClip(clips.remove(clips.size() - 1)); }
        public void clipCircle(float cx, float cy, float r) { g.clip(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2)); }
        public void rotate(float deg, float cx, float cy) { g.rotate(Math.toRadians(deg), cx, cy); }
        public void scale(float s, float cx, float cy) { g.translate(cx, cy); g.scale(s, s); g.translate(-cx, -cy); }
        public void circle(float cx, float cy, float r, int argb) { g.setColor(new Color(argb, true)); g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2)); }
        public void oval(float l, float t, float r, float b, int argb) { g.setColor(new Color(argb, true)); g.fill(new Ellipse2D.Float(l, t, r - l, b - t)); }
        public void roundRect(float l, float t, float r, float b, float rad, int argb) { g.setColor(new Color(argb, true)); g.fill(new RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2)); }
        public void rect(float l, float t, float r, float b, int argb) { g.setColor(new Color(argb, true)); g.fillRect((int) l, (int) t, (int) (r - l), (int) (b - t)); }
        public void wedge(float cx, float cy, float radius, float startDeg, float sweep, int argb) {
            g.setColor(new Color(argb, true));
            // Android sweep is clockwise; Arc2D extent is counter-clockwise, so negate.
            g.fill(new Arc2D.Float(cx - radius, cy - radius, radius * 2, radius * 2, -startDeg, -sweep, Arc2D.PIE));
        }
        public void ring(float cx, float cy, float radius, float stroke, int argb) { g.setColor(new Color(argb, true)); g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2)); }
        public void arc(float cx, float cy, float radius, float startDeg, float sweep, float stroke, int argb) {
            g.setColor(new Color(argb, true)); g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Float(cx - radius, cy - radius, radius * 2, radius * 2, -startDeg, -sweep, Arc2D.OPEN));
        }
        public void line(float x1, float y1, float x2, float y2, float stroke, int argb) { g.setColor(new Color(argb, true)); g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.drawLine((int) x1, (int) y1, (int) x2, (int) y2); }
        public void polygon(float[] xy, int argb) {
            Path2D path = new Path2D.Float();
            for (int i = 0; i < xy.length; i += 2) { if (i == 0) path.moveTo(xy[i], xy[i + 1]); else path.lineTo(xy[i], xy[i + 1]); }
            path.closePath(); g.setColor(new Color(argb, true)); g.fill(path);
        }
        public void gloss(float cx, float cy, float r) {
            save();
            g.clip(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
            g.setPaint(new java.awt.RadialGradientPaint(cx - r * 0.28f, cy - r * 0.34f, r, new float[]{0f, 0.45f, 1f}, new Color[]{new Color(0xAAFFFFFF, true), new Color(0x00FFFFFF, true), new Color(0x66000000, true)}));
            g.fill(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
            restore();
        }
        public void text(String s, float x, float y, float size, int argb, boolean center) {
            if (s == null) return;
            g.setFont(font.deriveFont(size));
            g.setColor(new Color(argb, true));
            float w = textWidth(s, size);
            java.awt.FontMetrics fm = g.getFontMetrics();
            float baseline = y - (fm.getAscent() + fm.getDescent()) / 2f + fm.getAscent();
            g.drawString(s, center ? x - w / 2f : x, baseline);
        }
        public float textWidth(String s, float size) { g.setFont(font.deriveFont(size)); return g.getFontMetrics().stringWidth(s == null ? "" : s); }
    }
}
