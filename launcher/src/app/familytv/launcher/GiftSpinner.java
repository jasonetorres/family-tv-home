package app.familytv.launcher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Full-screen Christmas gift wheel. OK spins, Up and Down move through a trivia answer, Back closes.
 *  A finished spin is counted even if the answer is wrong: nobody misses a gift. */
final class GiftSpinner extends FrameLayout {
    interface Host {
        float unit();
        boolean motion();
        void tick(float rate);
        void chime();
        void blip();
        SharedPreferences prefs();
        List<String> configPlayers();
    }

    static final int[] SLICE = {
        0xFFB4232C, 0xFFE0B15A, 0xFF1F6B45, 0xFFF6F1E4,
        0xFF8E2430, 0xFFC9A227, 0xFF2F8A5A, 0xFFFFF8EE
    };
    private static final int INK = 0xFF3A2418, CREAM = 0xFFFFF6E8, GOLD = 0xFFFFD56A;

    final Host host;
    final Random rng = new Random();
    final GiftPlay play = new GiftPlay();
    final ArrayList<String> names;
    final GiftRound.Tally tally;
    final ArrayList<GiftTrivia.Q> bank;
    final boolean fairOn, triviaOn;
    final String level;
    GiftTrivia.Q question;
    final Wheel wheel;
    final Fx fx;
    final TextView fairView, status, questionView, spin, again;
    final TextView[] answers = new TextView[4];
    final LinearLayout tallyBox;
    final Present present;
    ValueAnimator spinAnim, lidAnim;
    int spinGen, lastSeg = -1;
    long lastTick;
    float wheelCx, wheelCy, wheelR, presentOpen;
    boolean soundOn;

    GiftSpinner(android.content.Context context, Host host) {
        super(context);
        this.host = host;
        setClipChildren(false);
        SharedPreferences prefs = host.prefs();
        names = GiftRound.resolve(prefs.getString("gift_names", ""), host.configPlayers());
        tally = GiftRound.Tally.load(prefs.getString("gift_counts", ""), prefs.getString("gift_been", ""));
        GiftRound.prune(tally.been, names);
        fairOn = prefs.getBoolean("gift_fair", true);
        triviaOn = prefs.getBoolean("gift_trivia", false);
        String savedLevel = prefs.getString("gift_level", "easy");
        level = savedLevel == null || savedLevel.isEmpty() ? "easy" : savedLevel;
        soundOn = prefs.getBoolean("sound", true);
        bank = GiftTrivia.parse(readRaw());

        addView(new Backdrop(context), new LayoutParams(-1, -1));
        wheel = new Wheel(context);
        wheel.setLayerType(LAYER_TYPE_HARDWARE, null);
        addView(wheel, box(360, 360, 48, 128));

        FrameLayout card = new FrameLayout(context);
        card.setClipChildren(false);
        GradientDrawable glass = new GradientDrawable();
        glass.setColor(0xE614120F);
        glass.setCornerRadius(px(22));
        glass.setStroke(Math.max(1, px(1.2f)), 0x99FFD56A);
        card.setBackground(glass);
        card.addView(new HolidayDecor(context, host.unit(), HolidayDecor.CARD, false, false), new LayoutParams(-1, -1));
        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(px(20), px(18), px(20), px(16));
        col.setClipChildren(false);
        android.widget.ScrollView scroll = new android.widget.ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_NEVER);
        scroll.addView(col, new android.widget.ScrollView.LayoutParams(-1, -2));
        card.addView(scroll, new LayoutParams(-1, -1));
        addView(card, box(500, 420, 424, 100));

        fairView = label(13, GOLD);
        col.addView(fairView, line(-2, 18));
        TextView opened = label(12, 0x99FFFFFF);
        opened.setText("Gifts opened");
        LinearLayout.LayoutParams gap = line(-2, 16);
        gap.topMargin = px(8);
        col.addView(opened, gap);
        tallyBox = new LinearLayout(context);
        tallyBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(tallyBox, line(-1, -2));

        LinearLayout story = new LinearLayout(context);
        story.setOrientation(LinearLayout.HORIZONTAL);
        story.setGravity(Gravity.CENTER_VERTICAL);
        present = new Present(context);
        story.addView(present, new LinearLayout.LayoutParams(px(54), px(54)));
        status = label(16, CREAM);
        status.setSingleLine(false);
        status.setMaxLines(4);
        status.setLineSpacing(px(3), 1);
        LinearLayout.LayoutParams st = new LinearLayout.LayoutParams(0, -2, 1);
        st.leftMargin = px(8);
        story.addView(status, st);
        LinearLayout.LayoutParams storyLp = line(-1, -2);
        storyLp.topMargin = px(10);
        col.addView(story, storyLp);

        questionView = label(17, Color.WHITE);
        questionView.setSingleLine(false);
        questionView.setMaxLines(4);
        questionView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        questionView.setLineSpacing(px(3), 1);
        LinearLayout.LayoutParams ql = line(-1, -2);
        ql.topMargin = px(8);
        col.addView(questionView, ql);

        for (int i = 0; i < 4; i++) {
            final int index = i;
            TextView row = choice();
            row.setOnClickListener(v -> choose(index));
            row.setOnKeyListener((v, key, e) -> onAnswerKey(index, key, e));
            row.setOnFocusChangeListener((v, f) -> { paintAnswers(); if (f && play.phase == GiftPlay.Phase.TRIVIA) host.blip(); });
            answers[i] = row;
            LinearLayout.LayoutParams al = line(-1, 52);
            al.topMargin = px(6);
            col.addView(row, al);
        }
        for (int i = 0; i < 4; i++) answers[i].setId(View.generateViewId());
        for (int i = 0; i < 4; i++) {
            answers[i].setNextFocusUpId(answers[Math.max(0, i - 1)].getId());
            answers[i].setNextFocusDownId(answers[Math.min(3, i + 1)].getId());
            answers[i].setNextFocusLeftId(answers[i].getId());
            answers[i].setNextFocusRightId(answers[i].getId());
        }

        spin = choice();
        spin.setText("Spin");
        spin.setGravity(Gravity.CENTER);
        spin.setOnClickListener(v -> beginSpin());
        spin.setOnKeyListener((v, key, e) -> swallowArrows(key, e));
        LinearLayout.LayoutParams sl = line(-1, 48);
        sl.topMargin = px(12);
        col.addView(spin, sl);

        again = choice();
        again.setText("Next turn");
        again.setGravity(Gravity.CENTER);
        again.setOnClickListener(v -> nextTurn());
        again.setOnKeyListener((v, key, e) -> swallowArrows(key, e));
        LinearLayout.LayoutParams nl = line(-1, 48);
        nl.topMargin = px(8);
        col.addView(again, nl);

        TextView title = label(32, CREAM);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setLetterSpacing(-.03f);
        title.setShadowLayer(px(10), 0, px(1), 0xCC000000);
        title.setText("Gift spinner");
        addView(title, box(420, 40, 48, 28));
        TextView hint = label(14, 0xE6FFD56A);
        hint.setShadowLayer(px(8), 0, px(1), 0x99000000);
        hint.setText("OK spins   ·   Back closes");
        addView(hint, box(420, 22, 50, 72));

        fx = new Fx(context);
        addView(fx, new LayoutParams(-1, -1));
        setContentDescription("Gift spinner. OK spins the wheel. Back closes it.");
        showPhase();
    }

    void intro() { post(() -> { if (play.phase == GiftPlay.Phase.READY) spin.requestFocus(); }); }

    private void beginSpin() {
        if (play.phase != GiftPlay.Phase.READY) return;
        if (!play.ok(names, tally.been, fairOn, 0, rng)) return;
        showPhase();
        final int gen = ++spinGen;
        float current = wheel.getRotation();
        float sweep = 360f / names.size();
        float jitter = (rng.nextFloat() - 0.5f) * sweep * 0.45f;
        final float from = current, dist = GiftRound.spinDelta(current, play.landed, names.size(), jitter, 6 + rng.nextInt(2));
        lastSeg = GiftRound.segmentAt(current, names.size());
        if (spinAnim != null) spinAnim.cancel();
        spinAnim = ValueAnimator.ofFloat(0f, 1f);
        spinAnim.setDuration(host.motion() ? 5400 : 1100);
        spinAnim.setInterpolator(GiftRound::easeOut);
        spinAnim.addUpdateListener(a -> {
            if (gen != spinGen) return;
            float rot = from + dist * (float) a.getAnimatedValue();
            wheel.setRotation(rot);
            int seg = GiftRound.segmentAt(rot, names.size());
            if (seg != lastSeg) {
                lastSeg = seg;
                long now = SystemClock.uptimeMillis();
                if (soundOn && now - lastTick > 62) {
                    lastTick = now;
                    host.tick(0.88f + (1f - (float) a.getAnimatedValue()) * 0.42f);
                }
            }
        });
        spinAnim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (gen != spinGen || play.phase != GiftPlay.Phase.SPIN) return;
                wheel.setRotation(from + dist);
                question = triviaOn ? GiftTrivia.next(bank, level, GiftTrivia.sessionUsed, rng) : null;
                if (!play.finishSpin(triviaOn, question != null, tally.been, names, fairOn, tally)) return;
                persist();
                burst();
                if (soundOn) host.chime();
                showPhase();
            }
        });
        spinAnim.start();
    }

    private void choose(int index) {
        if (play.phase != GiftPlay.Phase.TRIVIA || question == null) return;
        play.focus = index;
        play.ok(names, tally.been, fairOn, question.answer, rng);
        if (play.correct) { burst(); if (soundOn) host.chime(); }
        showPhase();
    }

    private void nextTurn() {
        if (play.phase != GiftPlay.Phase.GIFT) return;
        play.ok(names, tally.been, fairOn, 0, rng);
        question = null;
        presentOpen = 0f;
        showPhase();
    }

    private boolean onAnswerKey(int index, int key, KeyEvent e) {
        if (e.getAction() != KeyEvent.ACTION_DOWN || play.phase != GiftPlay.Phase.TRIVIA) return false;
        if (key == KeyEvent.KEYCODE_DPAD_UP) { play.up(); answers[play.focus].requestFocus(); return true; }
        if (key == KeyEvent.KEYCODE_DPAD_DOWN) { play.down(4); answers[play.focus].requestFocus(); return true; }
        if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) return true;
        if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER || key == KeyEvent.KEYCODE_BUTTON_A) {
            choose(index); return true;
        }
        return false;
    }

    private boolean swallowArrows(int key, KeyEvent e) {
        if (e.getAction() != KeyEvent.ACTION_DOWN) return false;
        return key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN
            || key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    private void showPhase() {
        GiftPlay.Phase phase = play.phase;
        boolean asking = phase == GiftPlay.Phase.TRIVIA && question != null;
        boolean opened = phase == GiftPlay.Phase.GIFT;
        fairView.setText(fairLine());
        questionView.setVisibility(asking ? VISIBLE : GONE);
        if (asking) questionView.setText(question.prompt);
        for (int i = 0; i < 4; i++) {
            answers[i].setVisibility(asking ? VISIBLE : GONE);
            answers[i].setFocusable(asking);
            answers[i].setFocusableInTouchMode(asking);
            if (asking) answers[i].setText(question.choices[i]);
        }
        boolean spinning = phase == GiftPlay.Phase.SPIN;
        spin.setVisibility(phase == GiftPlay.Phase.READY || spinning ? VISIBLE : GONE);
        spin.setText(spinning ? "Spinning…" : "Spin");
        // Stay focusable while the wheel turns so OK does not fall through to the page behind it.
        spin.setFocusable(phase == GiftPlay.Phase.READY || spinning);
        spin.setFocusableInTouchMode(phase == GiftPlay.Phase.READY || spinning);
        again.setVisibility(opened ? VISIBLE : GONE);
        again.setFocusable(opened);
        again.setFocusableInTouchMode(opened);
        present.setVisibility(opened ? VISIBLE : GONE);
        if (phase == GiftPlay.Phase.READY) status.setText("OK spins the wheel.");
        else if (phase == GiftPlay.Phase.SPIN) status.setText("Round and round…");
        else if (asking) status.setText(names.get(play.landed) + ", your question.");
        else if (opened) {
            String who = GiftPlay.giftLine(names.get(play.landed));
            status.setText(question == null ? who : GiftPlay.triviaLine(play.correct, question.answerText) + "\n" + who);
            openLid();
        }
        paintSpin();
        paintAnswers();
        fillTally();
        wheel.invalidate();
        post(() -> {
            if (asking) answers[Math.max(0, Math.min(3, play.focus))].requestFocus();
            else if (opened) again.requestFocus();
            else if (phase == GiftPlay.Phase.READY) spin.requestFocus();
        });
    }

    private void openLid() {
        if (lidAnim != null) lidAnim.cancel();
        presentOpen = 0f;
        lidAnim = ValueAnimator.ofFloat(0f, 1f);
        lidAnim.setDuration(host.motion() ? 700 : 0);
        lidAnim.setInterpolator(GiftRound::easeOut);
        lidAnim.addUpdateListener(a -> { presentOpen = (float) a.getAnimatedValue(); present.invalidate(); });
        lidAnim.start();
    }

    private String fairLine() {
        if (!fairOn) return "Pure random · anyone can be picked";
        StringBuilder left = new StringBuilder();
        for (String name : names) if (!tally.been.contains(name)) {
            if (left.length() > 0) left.append(", ");
            left.append(name);
        }
        if (left.length() == 0 || tally.been.isEmpty()) return "Fair turns · a new round";
        return "Fair turns · still to go: " + left;
    }

    private void fillTally() {
        tallyBox.removeAllViews();
        boolean brief = play.phase == GiftPlay.Phase.TRIVIA || play.phase == GiftPlay.Phase.GIFT;
        for (int i = 0; i < names.size(); i++) {
            if (brief && i != play.landed) continue;
            boolean on = i == play.landed && play.phase != GiftPlay.Phase.READY;
            TextView row = label(brief ? 18 : 15, on ? GOLD : CREAM);
            row.setText(names.get(i) + "    " + GiftRound.giftLabel(tally.get(names.get(i))));
            if (on) row.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            LinearLayout.LayoutParams lp = line(-1, brief ? 26 : 22);
            tallyBox.addView(row, lp);
        }
    }

    private void paintSpin() {
        boolean ready = play.phase == GiftPlay.Phase.READY;
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(px(14));
        d.setColor(ready ? GOLD : 0x66FFD56A);
        spin.setBackground(d);
        spin.setTextColor(ready ? INK : 0xFF3A2418);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(px(14));
        g.setColor(GOLD);
        again.setBackground(g);
        again.setTextColor(INK);
    }

    private void paintAnswers() {
        for (int i = 0; i < 4; i++) {
            boolean f = answers[i].hasFocus();
            GradientDrawable d = new GradientDrawable();
            d.setCornerRadius(px(12));
            d.setColor(f ? 0xFFF7F3EA : 0x14FFFFFF);
            if (f) d.setStroke(px(2), GOLD);
            answers[i].setBackground(d);
            answers[i].setTextColor(f ? INK : CREAM);
        }
    }

    private void persist() {
        host.prefs().edit().putString("gift_counts", tally.countsText()).putString("gift_been", tally.beenText()).apply();
    }

    private void burst() {
        int[] cols = {GOLD, 0xFFE4453A, Color.WHITE, 0xFF3CB371, 0xFFF6F1E4, 0xFF7EB6FF};
        for (int i = 0; i < 72; i++) {
            Bit b = new Bit();
            double a = rng.nextDouble() * Math.PI * 2;
            float sp = px(1.1f + rng.nextFloat() * 3.4f);
            b.x = wheelCx; b.y = wheelCy - wheelR * 0.2f;
            b.vx = (float) Math.cos(a) * sp;
            b.vy = (float) Math.sin(a) * sp - px(2.4f);
            b.vr = (rng.nextFloat() - 0.5f) * 14f;
            b.w = px(3 + rng.nextInt(4));
            b.h = px(6 + rng.nextInt(6));
            b.life = 1f;
            b.color = cols[i % cols.length];
            fx.bits.add(b);
        }
        fx.invalidate();
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        wheelCx = wheel.getLeft() + wheel.getWidth() / 2f;
        wheelCy = wheel.getTop() + wheel.getHeight() / 2f;
        wheelR = wheel.getWidth() / 2f;
        fx.invalidate();
    }

    @Override protected void onDetachedFromWindow() {
        spinGen++;
        if (spinAnim != null) spinAnim.cancel();
        if (lidAnim != null) lidAnim.cancel();
        play.cancelSpin();
        super.onDetachedFromWindow();
    }

    private String readRaw() {
        int id = getResources().getIdentifier("gift_trivia", "raw", getContext().getPackageName());
        if (id == 0) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(getResources().openRawResource(id), StandardCharsets.UTF_8))) {
            String line; while ((line = r.readLine()) != null) sb.append(line).append('\n');
        } catch (java.io.IOException ignored) { return ""; }
        return sb.toString();
    }

    private int px(float v) { return Math.round(v * host.unit()); }
    private LayoutParams box(float w, float h, float x, float y) {
        LayoutParams p = new LayoutParams(px(w), px(h));
        p.leftMargin = px(x); p.topMargin = px(y); return p;
    }
    private LinearLayout.LayoutParams line(int w, int h) {
        return new LinearLayout.LayoutParams(w < 0 && w != -1 && w != -2 ? w : (w < 0 ? w : px(w)), h < 0 ? h : px(h));
    }
    private TextView label(float size, int color) {
        TextView t = new TextView(getContext());
        t.setTextColor(color);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(size));
        t.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }
    private TextView choice() {
        TextView t = label(15, CREAM);
        t.setSingleLine(false);
        t.setMaxLines(2);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(px(14), px(4), px(14), px(4));
        t.setFocusable(true);
        t.setFocusableInTouchMode(true);
        t.setSoundEffectsEnabled(false);
        return t;
    }

    private final class Backdrop extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Backdrop(android.content.Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0xFF16324A, 0xFF1A221C, 0xFF2A1416}, new float[]{0, .55f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            p.setColor(0x55FFFFFF);
            // A quiet ground of snow along the bottom, the same idea as the card caps on Home.
            c.drawOval(-w * .1f, h * .86f, w * 1.1f, h * 1.18f, p);
        }
    }

    private final class Wheel extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF oval = new RectF();
        Wheel(android.content.Context c) { super(c); setWillNotDraw(false); }
        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            setPivotX(w / 2f); setPivotY(h / 2f);
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f - px(8);
            oval.set(cx - r, cy - r, cx + r, cy + r);
            int n = names.size();
            float sweep = 360f / n;
            for (int i = 0; i < n; i++) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(SLICE[i % SLICE.length]);
                c.drawArc(oval, -90f + i * sweep + .4f, sweep - .8f, true, p);
            }
            if (play.landed >= 0 && play.phase != GiftPlay.Phase.READY) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(px(5));
                p.setColor(Color.WHITE);
                c.drawArc(oval, -90f + play.landed * sweep + 1.2f, sweep - 2.4f, true, p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(px(4));
            p.setColor(GOLD);
            c.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF1A120E);
            c.drawCircle(cx, cy, r * .2f, p);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            for (int i = 0; i < n; i++) {
                float mid = -90f + (i + .5f) * sweep;
                double rad = Math.toRadians(mid);
                float tx = cx + (float) Math.cos(rad) * r * .62f;
                float ty = cy + (float) Math.sin(rad) * r * .62f;
                float size = r * .13f;
                p.setTextSize(size);
                float maxW = (float) (r * .62f * Math.toRadians(sweep) * .82f);
                float measured = p.measureText(names.get(i));
                if (measured > maxW && measured > 0f) p.setTextSize(size * maxW / measured);
                p.setColor(i % 2 == 1 ? INK : CREAM);
                c.save();
                float rot = mid + 90f;
                if (Math.sin(rad) > 0.08) rot += 180f;
                c.rotate(rot, tx, ty);
                c.drawText(names.get(i), tx, ty - (p.ascent() + p.descent()) / 2f, p);
                c.restore();
            }
            // Hub stays upright while the slices turn.
            c.save();
            c.rotate(-getRotation(), cx, cy);
            drawBow(c, cx, cy - r * .02f, r * .11f);
            c.restore();
        }
        private void drawBow(Canvas c, float x, float y, float s) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(GOLD);
            RectF box = new RectF(x - s, y - s * .15f, x + s, y + s * 1.1f);
            c.drawRoundRect(box, s * .15f, s * .15f, p);
            p.setColor(0xFFE4453A);
            c.drawRect(x - s * .16f, y - s * .15f, x + s * .16f, y + s * 1.1f, p);
            p.setColor(0xFFFFE7A3);
            c.drawRoundRect(new RectF(x - s * 1.12f, y - s * .85f, x + s * 1.12f, y - s * .05f), s * .12f, s * .12f, p);
            p.setColor(0xFFE4453A);
            c.drawCircle(x - s * .45f, y - s * 1.05f, s * .38f, p);
            c.drawCircle(x + s * .45f, y - s * 1.05f, s * .38f, p);
        }
    }

    private final class Present extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Present(android.content.Context c) { super(c); setVisibility(GONE); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h);
            float x = w / 2f, y = h * .62f, bw = s * .34f, bh = s * .28f;
            p.setColor(GOLD);
            c.drawRoundRect(new RectF(x - bw, y - bh * .2f, x + bw, y + bh), px(2), px(2), p);
            p.setColor(0xFFE4453A);
            c.drawRect(x - s * .045f, y - bh * .2f, x + s * .045f, y + bh, p);
            c.save();
            c.translate(0, -presentOpen * s * .22f);
            p.setColor(0xFFFFE7A3);
            c.drawRoundRect(new RectF(x - bw * 1.08f, y - bh * 1.15f, x + bw * 1.08f, y - bh * .15f), px(2), px(2), p);
            p.setColor(0xFFE4453A);
            c.drawRect(x - s * .045f, y - bh * 1.15f, x + s * .045f, y - bh * .15f, p);
            c.drawCircle(x - s * .12f, y - bh * 1.35f, s * .08f, p);
            c.drawCircle(x + s * .12f, y - bh * 1.35f, s * .08f, p);
            c.restore();
        }
    }

    private static final class Bit { float x, y, vx, vy, rot, vr, w, h, life; int color; }

    private final class Fx extends View {
        final ArrayList<Bit> bits = new ArrayList<>();
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        final float[] flakeX = new float[42], flakeY = new float[42], flakeS = new float[42];
        long t0 = SystemClock.uptimeMillis(), last = t0;
        Fx(android.content.Context c) {
            super(c);
            setFocusable(false);
            setClickable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            Random r = new Random(12);
            for (int i = 0; i < flakeX.length; i++) {
                flakeX[i] = r.nextFloat(); flakeY[i] = r.nextFloat(); flakeS[i] = .6f + r.nextFloat() * 1.6f;
            }
        }
        @Override protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(.05f, (now - last) / 1000f);
            p.setStyle(Paint.Style.FILL);
            last = now;
            float t = (now - t0) / 1000f, w = getWidth(), h = getHeight();
            if (host.motion()) {
                p.setColor(Color.WHITE);
                for (int i = 0; i < flakeX.length; i++) {
                    float y = (flakeY[i] + t * (.015f + flakeS[i] * .01f)) % 1f;
                    p.setAlpha(i % 3 == 0 ? 180 : 110);
                    c.drawCircle(flakeX[i] * w, y * h, px(flakeS[i]), p);
                }
            }
            lights(c, w, t);
            if (wheelR > 0f) pointer(c);
            boolean alive = false;
            for (int i = bits.size() - 1; i >= 0; i--) {
                Bit b = bits.get(i);
                b.life -= dt * .45f;
                if (b.life <= 0f) { bits.remove(i); continue; }
                alive = true;
                b.vy += px(5.5f) * dt;
                b.x += b.vx * dt * 60f;
                b.y += b.vy * dt * 60f;
                b.rot += b.vr * dt * 60f;
                p.setColor(b.color);
                p.setAlpha((int) (255 * Math.max(0f, b.life)));
                c.save();
                c.translate(b.x, b.y);
                c.rotate(b.rot);
                c.drawRoundRect(new RectF(-b.w / 2f, -b.h / 2f, b.w / 2f, b.h / 2f), px(1), px(1), p);
                c.restore();
            }
            if ((alive || host.motion()) && isShown()) postInvalidateDelayed(32);
        }
        private void lights(Canvas c, float w, float t) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1, px(1.2f)));
            p.setColor(0xCC1A1C16);
            p.setAlpha(255);
            path.reset();
            int sag = 8;
            float seg = w / sag, mid = px(10), low = px(22);
            path.moveTo(0, mid);
            for (int s = 0; s < sag; s++) path.quadTo(s * seg + seg / 2f, low, (s + 1) * seg, mid);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            int[] bulbs = HolidayDecor.BULBS;
            int n = 0;
            for (int s = 0; s < sag; s++) for (int k = 1; k < 5; k++) {
                float q = k / 5f, x = s * seg + q * seg, y = mid + 4 * q * (1 - q) * (low - mid);
                float tw = host.motion() ? .55f + .45f * (float) Math.sin(t * (1.1f + (n % 4) * .3f) + n) : 1f;
                p.setColor(bulbs[n % bulbs.length]);
                p.setAlpha((int) (230 * tw));
                c.drawCircle(x, y, px(3.1f), p);
                n++;
            }
        }
        private void pointer(Canvas c) {
            float x = wheelCx, y = wheelCy - wheelR - px(2);
            Path tri = new Path();
            tri.moveTo(x, y + px(16));
            tri.lineTo(x - px(11), y - px(6));
            tri.lineTo(x + px(11), y - px(6));
            tri.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(GOLD);
            p.setAlpha(255);
            c.drawPath(tri, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(px(1.4f));
            p.setColor(0xFF8A1E24);
            c.drawPath(tri, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFE4453A);
            c.drawCircle(x, y - px(8), px(3.2f), p);
        }
    }
}
