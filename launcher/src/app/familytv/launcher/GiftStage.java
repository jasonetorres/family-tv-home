package app.familytv.launcher;

/** The Christmas game-show frame: wheel, lights, stockings, trivia board, and the winner slam. */
final class GiftStage {
    static final int[] FILL = {
        0xFFE4333A, 0xFF2FBE6A, 0xFFFFC53D, 0xFF3B7BFF,
        0xFFFF7A1C, 0xFFB85CFF, 0xFF21C8C0, 0xFFFF4F86
    };
    static final int GOLD = 0xFFFFD35A, CREAM = 0xFFFFF6EA, INK = 0xFF2A140C;
    static final int[] BULB = {0xFFE4453A, 0xFF3DDC78, 0xFFFFD35A, 0xFF5AA0FF, 0xFFFFF6EA};

    static int ink(int color) {
        int r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
        return (r * 3 + g * 6 + b) / 10 > 155 ? INK : CREAM;
    }

    static void paint(GiftPen pen, GiftScene s) {
        if (s.w < 10 || s.h < 10 || s.wheel == null || s.names.length == 0) return;
        pen.rect(0, 0, s.w, s.h, s.phase == GiftScene.GIFT && !s.board ? 0x00000000 : 0x8C100E14);
        snow(pen, s);
        lights(pen, s);
        WheelBox box = wheelBox(s);
        wheel(pen, s, box);
        pointer(pen, s, box);
        if (s.phase == GiftScene.READY || s.phase == GiftScene.SPIN) stockings(pen, s);
        if (s.board) trivia(pen, s, box);
        if (s.phase == GiftScene.GIFT && !s.board) reveal(pen, s, box);
    }

    static final class WheelBox { float cx, cy, r; }

    static WheelBox wheelBox(GiftScene s) {
        WheelBox b = new WheelBox();
        if (s.board) {
            b.r = Math.min(s.w, s.h) * 0.30f;
            b.cx = s.w * 0.24f;
            b.cy = s.h * 0.46f;
        } else {
            b.r = Math.min(s.w * 0.40f, s.h * 0.355f);
            b.cx = s.w * 0.50f;
            b.cy = s.h * 0.43f;
        }
        return b;
    }

    private static void snow(GiftPen pen, GiftScene s) {
        for (int layer = 0; layer < 3; layer++) {
            int count = 16 + layer * 10;
            float speed = 18 + layer * 22, size = 2.2f + layer * 1.6f;
            int alpha = 70 + layer * 55;
            for (int i = 0; i < count; i++) {
                float x = hash(i * 13 + layer * 90) * s.w;
                float y0 = hash(i * 29 + 7) * s.h;
                float y = (y0 + s.time * speed) % s.h;
                float drift = (float) Math.sin(s.time * 0.7f + i) * (6 + layer * 4);
                pen.circle(x + drift, y, size, (alpha << 24) | 0xFFFFFF);
            }
        }
    }

    private static float hash(int n) {
        int x = n * 1103515245 + 12345;
        return ((x >>> 8) & 0xFFFF) / 65535f;
    }

    private static void lights(GiftPen pen, GiftScene s) {
        int sag = 10;
        float y0 = s.h * 0.012f, y1 = s.h * 0.045f, seg = s.w / (float) sag;
        for (int i = 0; i < sag; i++) {
            pen.line(i * seg, y0, (i + 0.5f) * seg, y1, 2.2f, 0xFF241C14);
            pen.line((i + 0.5f) * seg, y1, (i + 1) * seg, y0, 2.2f, 0xFF241C14);
        }
        int n = 0;
        for (int i = 0; i < sag; i++) for (int k = 1; k <= 3; k++) {
            float q = k / 4f;
            float x = i * seg + q * seg;
            float y = y0 + (float) Math.sin(q * Math.PI) * (y1 - y0);
            float tw = 0.55f + 0.45f * (float) Math.sin(s.time * 2.4f + n * 1.3f);
            int col = BULB[n % BULB.length];
            pen.circle(x, y, s.h * 0.012f, ((int) (90 * tw) << 24) | (col & 0xFFFFFF));
            pen.circle(x, y, s.h * 0.0065f, col);
            n++;
        }
    }

    private static void wheel(GiftPen pen, GiftScene s, WheelBox b) {
        pen.oval(b.cx - b.r * 1.02f, b.cy - b.r * 0.92f, b.cx + b.r * 1.08f, b.cy + b.r * 1.16f, 0x55000000);
        pen.save();
        pen.rotate(s.rotation, b.cx, b.cy);
        if (s.spinSpeed > 0.35f) {
            float blur = 7f * s.spinSpeed;
            wedges(pen, s, b, -blur, 0x66FFFFFF);
        }
        wedges(pen, s, b, 0, 0xFFFFFFFF);
        pen.gloss(b.cx, b.cy, b.r);
        pen.ring(b.cx, b.cy, b.r * 0.985f, b.r * 0.055f, 0xFF8A5A12);
        pen.ring(b.cx, b.cy, b.r * 0.985f, b.r * 0.032f, GOLD);
        pegs(pen, s, b);
        pen.save();
        pen.rotate(-s.rotation, b.cx, b.cy);
        hub(pen, s, b);
        pen.restore();
        pen.restore();
        labels(pen, s, b);
        bulbs(pen, s, b);
    }

    private static void wedges(GiftPen pen, GiftScene s, WheelBox b, float extra, int tint) {
        float acc = 0;
        for (int i = 0; i < s.wheel.count; i++) {
            int col = FILL[s.wheel.owner[i] % FILL.length];
            if (tint != 0xFFFFFFFF) col = (tint & 0xFF000000) | (col & 0xFFFFFF);
            float sweep = Math.max(0.8f, s.wheel.sweep[i] - 0.7f);
            pen.wedge(b.cx, b.cy, b.r * 0.96f, -90f + acc + extra, sweep, col);
            acc += s.wheel.sweep[i];
        }
        if (s.wedge >= 0 && s.phase != GiftScene.READY && extra == 0) {
            float start = 0;
            for (int i = 0; i < s.wedge; i++) start += s.wheel.sweep[i];
            pen.arc(b.cx, b.cy, b.r * 0.90f, -90f + start + 1.2f, Math.max(4, s.wheel.sweep[s.wedge] - 2.4f), b.r * 0.02f, 0xEEFFFFFF);
        }
    }

    private static void pegs(GiftPen pen, GiftScene s, WheelBox b) {
        float acc = 0;
        for (int i = 0; i < s.wheel.count; i++) {
            double a = Math.toRadians(-90 + acc);
            float x1 = b.cx + (float) Math.cos(a) * b.r * 0.90f;
            float y1 = b.cy + (float) Math.sin(a) * b.r * 0.90f;
            float x2 = b.cx + (float) Math.cos(a) * b.r * 0.99f;
            float y2 = b.cy + (float) Math.sin(a) * b.r * 0.99f;
            pen.line(x1, y1, x2, y2, Math.max(3, b.r * 0.012f), 0xFF3A2410);
            acc += s.wheel.sweep[i];
        }
    }

    private static void labels(GiftPen pen, GiftScene s, WheelBox b) {
        float acc = 0;
        for (int i = 0; i < s.wheel.count; i++) {
            float mid = -90f + acc + s.wheel.sweep[i] * 0.5f + s.rotation;
            double rad = Math.toRadians(mid);
            int player = s.wheel.owner[i];
            String name = s.names[Math.min(player, s.names.length - 1)];
            int col = FILL[player % FILL.length];
            // Icons sit near the rim. Names sit in a band closer to the hub. The gap is bigger than
            // half the name plus the icon's box, so they cannot touch on a side slice or a thin one.
            float iconR = b.r * 0.80f, nameR = b.r * 0.46f, iconS = b.r * 0.042f;
            icon(pen, i % 6, b.cx + (float) Math.cos(rad) * iconR, b.cy + (float) Math.sin(rad) * iconR, iconS, ink(col));
            float size = b.r * 0.078f;
            double half = Math.toRadians(Math.max(12, s.wheel.sweep[i] * 0.42f));
            float chord = (float) (2 * nameR * Math.sin(half));
            float radial = (iconR - nameR) - iconS * 2.4f;
            float max = Math.min(chord, Math.max(24, radial * 2f));
            while (size > 12 && pen.textWidth(name, size) > max) size *= 0.88f;
            pen.text(name, b.cx + (float) Math.cos(rad) * nameR, b.cy + (float) Math.sin(rad) * nameR, size, ink(col), true);
            acc += s.wheel.sweep[i];
        }
    }

    private static void hub(GiftPen pen, GiftScene s, WheelBox b) {
        float r = b.r * 0.20f;
        pen.circle(b.cx, b.cy, r * 1.08f, 0xFF5C3A10);
        pen.circle(b.cx, b.cy, r, 0xFF7A1020);
        if (s.hubHot) pen.ring(b.cx, b.cy, r * 1.18f, Math.max(4, r * 0.08f), 0xEEFFFFFF);
        present(pen, b.cx, b.cy - r * 0.22f, r * 0.42f, 0);
        if (s.phase == GiftScene.READY) pen.text("SPIN", b.cx, b.cy + r * 0.62f, r * 0.32f, GOLD, true);
    }

    private static void bulbs(GiftPen pen, GiftScene s, WheelBox b) {
        int n = 28;
        float chase = s.time * (s.phase == GiftScene.SPIN ? 16f : 2.4f);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(-90 + i * (360f / n));
            float x = b.cx + (float) Math.cos(a) * b.r * 1.055f;
            float y = b.cy + (float) Math.sin(a) * b.r * 1.055f;
            float phase = (i - chase) % n;
            if (phase < 0) phase += n;
            float hot = s.phase == GiftScene.SPIN ? (0.45f + 0.55f * (float) Math.abs(Math.sin(s.time * 30 + i))) : (phase < 1.2f ? 1f : 0.28f);
            int col = BULB[i % BULB.length];
            pen.circle(x, y, b.r * 0.028f, ((int) (120 * hot) << 24) | (col & 0xFFFFFF));
            pen.circle(x, y, b.r * 0.016f, hot > 0.7f ? 0xFFFFFFFF : col);
        }
    }

    private static void pointer(GiftPen pen, GiftScene s, WheelBox b) {
        float x = b.cx, y = b.cy - b.r * 0.98f;
        pen.save();
        pen.rotate(s.flap, x, y);
        pen.polygon(new float[]{x, y + b.r * 0.13f, x - b.r * 0.07f, y - b.r * 0.045f, x + b.r * 0.07f, y - b.r * 0.045f}, GOLD);
        pen.circle(x, y - b.r * 0.02f, b.r * 0.04f, 0xFFB4232C);
        pen.restore();
    }

    private static void stockings(GiftPen pen, GiftScene s) {
        int n = s.names.length;
        float gap = s.w * 0.018f;
        float left = s.w * 0.05f, right = s.w * 0.95f;
        float slot = (right - left) / n;
        float body = s.h * 0.155f;
        float top = s.h * 0.80f;
        for (int i = 0; i < n; i++) {
            float x = left + i * slot + gap;
            float bw = slot - gap * 2;
            int col = FILL[i % FILL.length];
            int stack = Math.min(5, s.gifts[i]);
            float giftH = body * 0.18f;
            for (int g = 0; g < stack; g++) {
                float gy = top - (g + 1) * (giftH + 3);
                float gx = x + bw * 0.46f, gw = bw * 0.36f;
                pen.roundRect(gx, gy, gx + gw, gy + giftH, 3, g % 2 == 0 ? GOLD : 0xFFE4453A);
                pen.rect(gx + gw * 0.42f, gy, gx + gw * 0.58f, gy + giftH, g % 2 == 0 ? 0xFFE4453A : GOLD);
            }
            stocking(pen, x, top, bw, body, col);
            String name = s.names[i];
            float size = Math.min(body * 0.15f, 24);
            while (size > 11 && pen.textWidth(name, size) > bw * 0.46f) size *= 0.9f;
            pen.text(name, x + bw * 0.42f, top + body * 0.20f, size, INK, true);
            if (s.gifts[i] > 0) pen.text(String.valueOf(s.gifts[i]), x + bw * 0.42f, top + body * 0.48f, size, CREAM, true);
        }
    }

    /** A hanging stocking: loop, fluffy cuff, tall slanted leg, curved heel, and a toe that points to the side. */
    private static void stocking(GiftPen pen, float x, float y, float w, float h, int col) {
        float cx = x + w * 0.40f;
        pen.roundRect(x + w * 0.22f, y + h * 0.76f, x + w * 0.96f, y + h * 0.96f, h * 0.11f, col);
        pen.circle(x + w * 0.88f, y + h * 0.86f, h * 0.10f, col);
        pen.circle(x + w * 0.26f, y + h * 0.88f, h * 0.09f, col);
        pen.save();
        pen.rotate(8f, cx, y + h * 0.82f);
        pen.roundRect(cx - w * 0.12f, y + h * 0.22f, cx + w * 0.12f, y + h * 0.88f, h * 0.14f, col);
        pen.restore();
        float cuffL = cx - w * 0.24f, cuffR = cx + w * 0.24f;
        pen.roundRect(cuffL, y + h * 0.10f, cuffR, y + h * 0.34f, h * 0.1f, 0xFFFFF8EE);
        for (int k = 0; k < 5; k++) pen.circle(cuffL + (cuffR - cuffL) * (k + 0.5f) / 5f, y + h * 0.12f, h * 0.05f, 0xFFFFF8EE);
        float loopX = cuffL + w * 0.05f;
        pen.line(loopX, y - h * 0.01f, loopX, y + h * 0.12f, Math.max(4f, h * 0.03f), 0xFF2A160C);
        pen.ring(loopX, y - h * 0.07f, h * 0.06f, Math.max(4.5f, h * 0.04f), 0xFF2A160C);
    }

    private static void trivia(GiftPen pen, GiftScene s, WheelBox wheel) {
        float l = s.w * 0.40f, t = s.h * 0.10f, r = s.w * 0.96f, b = s.h * 0.90f;
        pen.roundRect(l, t, r, b, 28, 0xF0141018);
        pen.roundRect(l + 8, t + 8, r - 8, b - 8, 22, 0x00000000);
        pen.ring((l + r) / 2, t + (b - t) * 0.16f, s.h * 0.055f, 8, 0x33FFFFFF);
        float remain = Math.max(0, s.countdown / GiftOdds.COUNTDOWN);
        pen.arc((l + r) / 2, t + (b - t) * 0.16f, s.h * 0.055f, -90, 360 * remain, 8, remain < 0.25f ? 0xFFE4453A : GOLD);
        pen.text(String.valueOf(Math.max(0, (int) Math.ceil(s.countdown))), (l + r) / 2, t + (b - t) * 0.16f, s.h * 0.04f, CREAM, true);
        String who = s.landed >= 0 && s.landed < s.names.length ? s.names[s.landed] : "";
        pen.text(who, (l + r) / 2, t + (b - t) * 0.28f, s.h * 0.035f, GOLD, true);
        wrap(pen, s.question, l + 36, t + (b - t) * 0.34f, r - l - 72, s.h * 0.038f, CREAM, s.h * 0.046f);
        if (!s.banner.isEmpty()) pen.text(s.banner, (l + r) / 2, t + (b - t) * 0.48f, s.h * 0.04f, s.correct ? 0xFF7DFFB0 : GOLD, true);
        float gridTop = t + (b - t) * 0.52f;
        float gap = 14;
        float tw = (r - l - 48 - gap) / 2f;
        float th = (b - gridTop - 28 - gap) / 2f;
        int[] tile = {0xFFE4333A, 0xFF2FBE6A, 0xFFFFC53D, 0xFF3B7BFF};
        String[] letter = {"A", "B", "C", "D"};
        for (int i = 0; i < 4; i++) {
            int col = i % 2, row = i / 2;
            float x = l + 24 + col * (tw + gap);
            float y = gridTop + row * (th + gap);
            boolean hot = i == s.focus && !s.showAnswer;
            boolean right = s.showAnswer && i == s.answer;
            int color = tile[i];
            if (s.showAnswer && !right) color = (0x66 << 24) | (color & 0xFFFFFF);
            pen.roundRect(x, y, x + tw, y + th, 18, color);
            if (hot || right) {
                float pulse = right ? 0.65f + 0.35f * (float) Math.sin(s.time * 16) : 1f;
                pen.roundRect(x - 12, y - 12, x + tw + 12, y + th + 12, 26, ((int) (255 * pulse) << 24) | 0xFFFFFF);
                pen.roundRect(x, y, x + tw, y + th, 18, color);
            }
            pen.circle(x + th * 0.38f, y + th * 0.5f, th * 0.28f, 0xCC1A100C);
            pen.text(letter[i], x + th * 0.38f, y + th * 0.5f, th * 0.32f, CREAM, true);
            String choice = s.choices[i] == null ? "" : s.choices[i];
            float size = th * 0.30f;
            float max = tw - th * 0.85f;
            while (size > 16 && pen.textWidth(choice, size) > max) size *= 0.88f;
            pen.text(choice, x + th * 0.75f + max / 2f, y + th * 0.5f, size, ink(tile[i]), true);
        }
    }

    private static void reveal(GiftPen pen, GiftScene s, WheelBox box) {
        pen.rect(0, 0, s.w, s.h, 0xD0100C12);
        confetti(pen, s);
        String name = s.landed >= 0 && s.landed < s.names.length ? s.names[s.landed] : "";
        float pop = pop(s.slam);
        float cx = s.w * 0.5f;
        float py = s.h * 0.50f, ps = s.h * 0.12f;
        burstGlow(pen, cx, py, ps, s.lid, s.time);
        present(pen, cx, py, ps, s.lid);
        float cy = s.h * 0.15f;
        float nameSize = s.h * 0.12f;
        pen.save();
        pen.scale(pop, cx, cy);
        pen.text(name, cx + 5, cy + 8, nameSize, 0xCC000000, true);
        pen.text(name, cx, cy, nameSize, GOLD, true);
        pen.restore();
        String line = s.timedOut && s.question != null && !s.question.isEmpty()
            ? GiftPlay.timeoutLine(answerText(s))
            : (s.question != null && !s.question.isEmpty() ? GiftPlay.triviaLine(s.correct, answerText(s)) : GiftPlay.giftLine(name));
        centerWrap(pen, line, cx, s.h * 0.74f, s.w * 0.72f, s.h * 0.046f, CREAM, s.h * 0.056f);
        float bw = s.w * 0.28f, bh = s.h * 0.08f;
        float bx = cx - bw / 2, by = s.h * 0.86f;
        pen.roundRect(bx, by, bx + bw, by + bh, 18, GOLD);
        pen.text("NEXT TURN", cx, by + bh / 2, bh * 0.38f, INK, true);
    }

    private static String answerText(GiftScene s) {
        if (s.answer < 0 || s.answer > 3 || s.choices[s.answer] == null) return "";
        return s.choices[s.answer];
    }

    private static float pop(float t) {
        if (t <= 0f) return 0.15f;
        if (t >= 1f) return 1f;
        float s = 1f - (float) Math.pow(1f - t, 3);
        return s * (1f + 0.16f * (float) Math.sin(t * Math.PI));
    }

    private static void confetti(GiftPen pen, GiftScene s) {
        if (s.burstAge < 0 || s.burstAge > 4.2f) return;
        int n = 150;
        int[] cols = {GOLD, 0xFFE4453A, 0xFFFFFFFF, 0xFF3DDC78, 0xFF5AA0FF, CREAM, 0xFFFF7A1C, 0xFFB85CFF, 0xFF21C8C0, 0xFFFF4F86};
        for (int i = 0; i < n; i++) {
            float born = hash(s.burstSeed + i * 5) * 0.45f;
            float age = s.burstAge - born;
            if (age < 0f) continue;
            float life = 1f - age / 3.6f;
            if (life <= 0f) continue;
            float ang = hash(s.burstSeed + i * 11) * 6.283185f;
            float sp = 60 + hash(s.burstSeed + i * 19) * 980;
            float vx = (float) Math.cos(ang) * sp;
            float vy = (float) Math.sin(ang) * sp - 280;
            float flutter = (float) Math.sin(age * (5 + hash(s.burstSeed + i) * 9) + i) * (16 + hash(s.burstSeed + i * 7) * 48);
            float x = s.w * (0.18f + hash(s.burstSeed + i * 13) * 0.64f) + vx * age * 0.55f + flutter;
            float y = s.h * 0.22f + vy * age + 780 * age * age;
            if (y > s.h + 30 || x < -40 || x > s.w + 40) continue;
            float spin = (hash(s.burstSeed + i * 23) - 0.5f) * 640f * age;
            float pw = 14 + hash(s.burstSeed + i * 29) * 26;
            float ph = 10 + hash(s.burstSeed + i * 31) * 18;
            int argb = ((int) (255 * Math.min(1f, life * 1.3f)) << 24) | (cols[i % cols.length] & 0xFFFFFF);
            pen.save();
            pen.rotate(spin, x, y);
            if (i % 4 == 0) pen.circle(x, y, pw * 0.42f, argb);
            else pen.roundRect(x - pw / 2, y - ph / 2, x + pw / 2, y + ph / 2, 3, argb);
            pen.restore();
        }
    }

    /** Warm glow and a ring of sparkles behind the opening present. */
    private static void burstGlow(GiftPen pen, float cx, float cy, float s, float lid, float time) {
        pen.circle(cx, cy, s * (2.1f + lid * 0.7f), 0x44FFD35A);
        pen.circle(cx, cy - s * 0.2f, s * (1.25f + lid * 0.35f), 0x55FFFFFF);
        for (int i = 0; i < 14; i++) {
            double a = Math.toRadians(i * (360f / 14f) + time * 25 + lid * 30);
            float len = s * (1.55f + (i % 3) * 0.28f + lid * 0.65f);
            float x = cx + (float) Math.cos(a) * len;
            float y = cy + (float) Math.sin(a) * len * 0.72f;
            pen.polygon(star(x, y, s * (0.10f + (i % 2) * 0.05f)), i % 2 == 0 ? GOLD : 0xFFFFFFFF);
        }
    }

    private static void wrap(GiftPen pen, String text, float x, float y, float max, float size, int color, float step) {
        if (text == null || text.isEmpty()) return;
        String[] words = text.split(" ");
        String line = "";
        float yy = y;
        int lines = 0;
        for (String word : words) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (pen.textWidth(next, size) > max && !line.isEmpty()) {
                pen.text(line, x, yy, size, color, false);
                yy += step;
                line = word;
                if (++lines == 3) return;
            } else line = next;
        }
        if (!line.isEmpty() && lines < 4) pen.text(line, x, yy, size, color, false);
    }

    /** Each wrapped line is centered on x. */
    private static void centerWrap(GiftPen pen, String text, float x, float y, float max, float size, int color, float step) {
        if (text == null || text.isEmpty()) return;
        String[] words = text.split(" ");
        String line = "";
        float yy = y;
        int lines = 0;
        for (int i = 0; i <= words.length; i++) {
            String word = i < words.length ? words[i] : null;
            String next = word == null || line.isEmpty() ? word : line + " " + word;
            boolean overflow = next != null && pen.textWidth(next, size) > max && !line.isEmpty();
            if (word == null || overflow) {
                pen.text(line, x, yy, size, color, true);
                yy += step;
                line = word == null ? "" : word;
                if (++lines == 3) return;
            } else line = next;
        }
    }

    private static void present(GiftPen pen, float cx, float cy, float s, float lid) {
        pen.roundRect(cx - s, cy - s * 0.05f, cx + s, cy + s * 1.15f, s * 0.08f, 0xFFE8C14A);
        pen.rect(cx - s * 0.12f, cy - s * 0.05f, cx + s * 0.12f, cy + s * 1.15f, 0xFFE4453A);
        pen.rect(cx - s, cy + s * 0.35f, cx + s, cy + s * 0.58f, 0xFFE4453A);
        float lift = lid * s * 1.85f;
        float hingeX = cx - s * 0.95f, hingeY = cy - s * 0.15f - lift;
        pen.save();
        pen.rotate(-28f * lid, hingeX, hingeY);
        pen.roundRect(cx - s * 1.08f, cy - s * 0.95f - lift, cx + s * 1.08f, cy - s * 0.12f - lift, s * 0.08f, 0xFFFFE7A0);
        pen.rect(cx - s * 0.12f, cy - s * 0.95f - lift, cx + s * 0.12f, cy - s * 0.12f - lift, 0xFFE4453A);
        pen.circle(cx - s * 0.38f, cy - s * 1.18f - lift, s * 0.28f, 0xFFCC2430);
        pen.circle(cx + s * 0.38f, cy - s * 1.18f - lift, s * 0.28f, 0xFFCC2430);
        pen.circle(cx, cy - s * 1.05f - lift, s * 0.12f, GOLD);
        pen.restore();
    }

    private static void icon(GiftPen pen, int kind, float x, float y, float s, int color) {
        switch (kind) {
            case 0:
                pen.roundRect(x - s, y - s * 0.2f, x + s, y + s, s * 0.15f, color);
                pen.rect(x - s * 0.16f, y - s * 0.2f, x + s * 0.16f, y + s, 0xFF7A1020);
                pen.circle(x - s * 0.35f, y - s * 0.55f, s * 0.28f, color);
                pen.circle(x + s * 0.35f, y - s * 0.55f, s * 0.28f, color);
                break;
            case 1:
                pen.circle(x, y + s * 0.15f, s * 0.55f, color);
                pen.roundRect(x - s * 0.22f, y - s * 0.7f, x + s * 0.22f, y - s * 0.28f, s * 0.1f, color);
                break;
            case 2:
                pen.polygon(star(x, y, s * 0.85f), color);
                break;
            case 3:
                pen.line(x - s * 0.35f, y + s * 0.45f, x + s * 0.25f, y - s * 0.15f, s * 0.28f, color);
                pen.circle(x + s * 0.05f, y - s * 0.42f, s * 0.32f, color);
                break;
            case 4:
                pen.polygon(new float[]{x, y - s * 0.7f, x + s * 0.55f, y + s * 0.1f, x - s * 0.55f, y + s * 0.1f}, color);
                pen.polygon(new float[]{x, y - s * 0.15f, x + s * 0.75f, y + s * 0.75f, x - s * 0.75f, y + s * 0.75f}, color);
                break;
            default:
                for (int k = 0; k < 6; k++) {
                    double a = Math.toRadians(-90 + k * 60);
                    pen.line(x, y, x + (float) Math.cos(a) * s, y + (float) Math.sin(a) * s, Math.max(2, s * 0.16f), color);
                }
                pen.circle(x, y, s * 0.22f, color);
        }
    }

    private static float[] star(float x, float y, float s) {
        float[] p = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(-90 + i * 36);
            float r = i % 2 == 0 ? s : s * 0.42f;
            p[i * 2] = x + (float) Math.cos(a) * r;
            p[i * 2 + 1] = y + (float) Math.sin(a) * r;
        }
        return p;
    }
}
