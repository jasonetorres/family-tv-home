package app.familytv.launcher;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Random;

/** Full-screen Christmas wheel. OK spins, arrows move the trivia board, Back closes. */
final class GiftSpinner extends View {
    interface Host {
        boolean motion();
        void tick(float rate);
        void chime();
        void fanfare();
        void soft();
        void blip();
        void stage(boolean on);
        SharedPreferences prefs();
        String configJson();
    }

    final Host host;
    final Random rng = new Random();
    final GiftPlay play = new GiftPlay();
    final GiftScene scene = new GiftScene();
    final CanvasGiftPen pen = new CanvasGiftPen();
    final ArrayList<GiftTrivia.Q> bank = new ArrayList<>();
    GiftOdds.Roster roster;
    GiftOdds.Table odds;
    GiftRound.Tally tally;
    GiftOdds.Wheel plan;
    boolean fairOn, triviaOn, soundOn, spinning, holding, alive;
    String level = "easy";
    GiftTrivia.Q question;
    int spinGen, lastWedge = -1, undoPlayer = -1, undoLast = -1;
    float spinFrom, spinDist, spinT, spinDur;
    long holdUntil, lastFrame;
    final Runnable frame = this::onFrame;

    GiftSpinner(android.content.Context context, Host host) {
        super(context);
        this.host = host;
        setFocusable(true);
        setFocusableInTouchMode(true);
        setBackgroundColor(0);
        int font = context.getResources().getIdentifier("lilita_one", "font", context.getPackageName());
        if (font != 0) pen.face = context.getResources().getFont(font);
        else pen.face = Typeface.create("sans-serif-black", Typeface.BOLD);
        SharedPreferences prefs = host.prefs();
        roster = GiftOdds.resolve(prefs.getString("gift_names", ""), prefs.getString("gift_weights", ""), host.configJson());
        int last = roster.names.indexOf(prefs.getString("gift_last", ""));
        odds = new GiftOdds.Table(roster.weight, GiftOdds.loadTaken(prefs.getString("gift_taken", ""), roster.names), last);
        tally = GiftRound.Tally.load(prefs.getString("gift_counts", ""), prefs.getString("gift_been", ""));
        GiftRound.prune(tally.been, roster.names);
        fairOn = prefs.getBoolean("gift_fair", true);
        triviaOn = prefs.getBoolean("gift_trivia", false);
        String saved = prefs.getString("gift_level", "easy");
        level = saved == null || saved.isEmpty() ? "easy" : saved;
        soundOn = prefs.getBoolean("sound", true);
        plan = GiftOdds.wheel(roster.weight);
        bank.addAll(GiftTrivia.parse(readRaw()));
        scene.names = roster.names.toArray(new String[0]);
        scene.weight = roster.weight;
        scene.wheel = plan;
        scene.gifts = new int[roster.names.size()];
        for (int i = 0; i < scene.gifts.length; i++) scene.gifts[i] = tally.get(roster.names.get(i));
        scene.phase = GiftScene.READY;
        scene.hubHot = true;
        setContentDescription("Gift spinner. Press OK to spin. Press Back to close.");
    }

    void intro() { host.stage(true); alive = true; lastFrame = SystemClock.uptimeMillis(); post(this::requestFocus); post(frame); }

    private void onFrame() {
        if (!alive) return;
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        scene.time += dt;
        scene.flap *= (float) Math.pow(0.05, dt);
        if (spinning) advanceSpin(dt);
        if (play.phase == GiftPlay.Phase.TRIVIA && !holding) {
            scene.countdown -= dt;
            if (scene.countdown <= 0) timeout();
        }
        if (scene.burstAge >= 0) scene.burstAge += dt;
        if (play.phase == GiftPlay.Phase.GIFT && !holding && scene.slam < 1f) {
            scene.slam = Math.min(1f, scene.slam + dt / 0.7f);
            scene.lid = Math.min(1f, scene.lid + dt / 0.85f);
        }
        publish();
        invalidate();
        postDelayed(frame, 32);
    }

    private void advanceSpin(float dt) {
        spinT = Math.min(1f, spinT + dt / spinDur);
        scene.rotation = spinFrom + spinDist * GiftOdds.drama(spinT);
        float ahead = GiftOdds.drama(Math.min(1f, spinT + 0.02f));
        scene.spinSpeed = Math.min(1f, Math.abs(ahead - GiftOdds.drama(spinT)) * 10f);
        int at = plan.at(scene.rotation);
        if (at != lastWedge) {
            lastWedge = at;
            scene.flap = at % 2 == 0 ? 22f : -22f;
            if (soundOn) host.tick(0.86f + scene.spinSpeed * 0.45f);
        }
        if (spinT >= 1f) { spinning = false; scene.spinSpeed = 0; land(); }
    }

    private void beginSpin() {
        if (play.phase != GiftPlay.Phase.READY || spinning) return;
        undoLast = odds.last;
        if (!play.ok(roster.names, odds, fairOn, 0, rng)) return;
        undoPlayer = fairOn ? play.landed : -1;
        scene.wedge = plan.wedgeFor(play.landed, rng);
        scene.landed = play.landed;
        scene.phase = GiftScene.SPIN;
        scene.hubHot = false;
        scene.board = false;
        float jitter = rng.nextFloat() * 2f - 1f;
        spinFrom = scene.rotation;
        spinDist = plan.spinDelta(spinFrom, scene.wedge, jitter, 7);
        spinT = 0;
        spinDur = host.motion() ? 6.6f : 1.3f;
        lastWedge = plan.at(scene.rotation);
        spinning = true;
        spinGen++;
    }

    private void land() {
        undoPlayer = -1;
        question = triviaOn ? GiftTrivia.next(bank, level, GiftTrivia.sessionUsed, rng) : null;
        if (!play.finishSpin(triviaOn, question != null, tally.been, roster.names, fairOn, tally)) return;
        for (int i = 0; i < scene.gifts.length; i++) scene.gifts[i] = tally.get(roster.names.get(i));
        persist();
        scene.burstAge = 0;
        scene.burstSeed = rng.nextInt(10000);
        scene.landed = play.landed;
        if (play.phase == GiftPlay.Phase.TRIVIA && question != null) {
            scene.phase = GiftScene.TRIVIA;
            scene.board = true;
            scene.countdown = GiftOdds.COUNTDOWN;
            scene.question = question.prompt;
            scene.choices = question.choices;
            scene.answer = question.answer;
            scene.focus = 0;
            scene.showAnswer = false;
            scene.banner = "";
            if (soundOn) host.chime();
        } else openGiftMoment(false);
    }

    private void choose() {
        if (holding || play.phase != GiftPlay.Phase.TRIVIA || question == null) return;
        play.focus = scene.focus;
        play.ok(roster.names, odds, fairOn, question.answer, rng);
        flashThenGift();
    }

    private void timeout() {
        if (play.phase != GiftPlay.Phase.TRIVIA) return;
        play.expire();
        flashThenGift();
    }

    private void flashThenGift() {
        holding = true;
        scene.showAnswer = true;
        scene.correct = play.correct;
        scene.timedOut = play.timedOut;
        scene.banner = play.timedOut ? "TIME'S UP" : (play.correct ? "YES!" : "OH, SO CLOSE!");
        scene.burstAge = 0;
        scene.burstSeed = rng.nextInt(10000);
        if (soundOn) { if (play.correct) host.chime(); else host.soft(); }
        holdUntil = SystemClock.uptimeMillis() + 1100;
        postDelayed(() -> { if (alive) openGiftMoment(true); }, 1100);
    }

    private void openGiftMoment(boolean fromBoard) {
        holding = false;
        scene.board = false;
        scene.phase = GiftScene.GIFT;
        scene.slam = 0;
        scene.lid = 0;
        scene.hubHot = false;
        if (scene.burstAge < 0) { scene.burstAge = 0; scene.burstSeed = rng.nextInt(10000); }
        if (soundOn) host.fanfare();
    }

    private void nextTurn() {
        if (holding || play.phase != GiftPlay.Phase.GIFT) return;
        play.ok(roster.names, odds, fairOn, 0, rng);
        question = null;
        scene.phase = GiftScene.READY;
        scene.board = false;
        scene.banner = "";
        scene.showAnswer = false;
        scene.slam = 0;
        scene.lid = 0;
        scene.burstAge = -1;
        scene.hubHot = true;
        scene.wedge = -1;
    }

    private void publish() {
        scene.phase = holding && scene.board ? GiftScene.TRIVIA : phaseId();
        scene.focus = play.focus;
        scene.correct = play.correct;
        scene.timedOut = play.timedOut;
    }

    private int phaseId() {
        switch (play.phase) {
            case SPIN: return GiftScene.SPIN;
            case TRIVIA: return GiftScene.TRIVIA;
            case GIFT: return GiftScene.GIFT;
            default: return GiftScene.READY;
        }
    }

    private void persist() {
        host.prefs().edit()
            .putString("gift_counts", tally.countsText())
            .putString("gift_been", tally.beenText())
            .putString("gift_taken", GiftOdds.saveTaken(roster.names, odds.taken))
            .putString("gift_last", odds.last >= 0 && odds.last < roster.names.size() ? roster.names.get(odds.last) : "")
            .apply();
    }

    private void undoFair() {
        if (undoPlayer >= 0 && undoPlayer < odds.taken.length) odds.taken[undoPlayer] = Math.max(0, odds.taken[undoPlayer] - 1);
        odds.last = undoLast;
        undoPlayer = -1;
    }

    @Override protected void onDraw(Canvas canvas) {
        scene.w = getWidth();
        scene.h = getHeight();
        pen.bind(canvas);
        GiftStage.paint(pen, scene);
    }

    @Override public boolean onKeyDown(int key, KeyEvent event) {
        if (key == KeyEvent.KEYCODE_BACK) return false;
        if (holding) return true;
        if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER || key == KeyEvent.KEYCODE_BUTTON_A) {
            if (play.phase == GiftPlay.Phase.READY) beginSpin();
            else if (play.phase == GiftPlay.Phase.TRIVIA) choose();
            else if (play.phase == GiftPlay.Phase.GIFT) nextTurn();
            return true;
        }
        if (play.phase == GiftPlay.Phase.TRIVIA) {
            if (key == KeyEvent.KEYCODE_DPAD_UP) { play.up(); host.blip(); return true; }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) { play.down(); host.blip(); return true; }
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) { play.left(); host.blip(); return true; }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) { play.right(); host.blip(); return true; }
        }
        return key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN || key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    @Override protected void onDetachedFromWindow() {
        alive = false;
        removeCallbacks(frame);
        if (spinning && !play.awarded) { undoFair(); play.cancelSpin(); }
        spinning = false;
        host.stage(false);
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
}
