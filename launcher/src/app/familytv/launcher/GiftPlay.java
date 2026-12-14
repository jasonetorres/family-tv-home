package app.familytv.launcher;

import java.util.List;
import java.util.Random;
import java.util.Set;

/** Remote steps for one visit to the gift spinner. The view calls these from OK, Up, Down, and Back;
 *  the same calls are what the desktop check drives, so the wheel and the trivia stay in one place. */
final class GiftPlay {
    enum Phase { READY, SPIN, TRIVIA, GIFT }

    Phase phase = Phase.READY;
    int landed = -1;
    int focus;
    boolean correct;
    boolean awarded;
    boolean closed;

    boolean timedOut;

    /** OK or Enter. Returns true when a spin should start. {@code odds} is updated when a fair spin begins. */
    boolean ok(List<String> players, GiftOdds.Table odds, boolean fair, int answerIndex, Random rng) {
        if (closed || players.isEmpty()) return false;
        if (phase == Phase.READY) {
            landed = odds.pick(fair, rng);
            awarded = false;
            correct = false;
            timedOut = false;
            focus = 0;
            phase = Phase.SPIN;
            return true;
        }
        if (phase == Phase.SPIN) return false;
        if (phase == Phase.TRIVIA) {
            correct = focus == answerIndex;
            phase = Phase.GIFT;
            return false;
        }
        phase = Phase.READY;
        landed = -1;
        focus = 0;
        correct = false;
        timedOut = false;
        return false;
    }

    /** The wheel has stopped. Counts the gift, then opens trivia or the unwrap. */
    boolean finishSpin(boolean trivia, boolean haveQuestion, Set<String> been, List<String> players, boolean fair, GiftRound.Tally tally) {
        if (phase != Phase.SPIN || awarded || landed < 0 || landed >= players.size()) return false;
        awarded = true;
        GiftRound.commit(been, players, landed, fair);
        tally.bump(players.get(landed));
        if (trivia && haveQuestion) { phase = Phase.TRIVIA; focus = 0; }
        else phase = Phase.GIFT;
        return true;
    }

    /** Back or a cancelled spin before the wheel stops: nobody is charged a turn. */
    void cancelSpin() {
        if (phase == Phase.SPIN && !awarded) { phase = Phase.READY; landed = -1; }
    }

    /** Trivia tiles are a 2×2 board: A B / C D. */
    void move(int dx, int dy) {
        if (phase != Phase.TRIVIA) return;
        int col = focus % 2, row = focus / 2;
        col = Math.max(0, Math.min(1, col + dx));
        row = Math.max(0, Math.min(1, row + dy));
        focus = row * 2 + col;
    }

    void up() { move(0, -1); }
    void down() { move(0, 1); }
    void left() { move(-1, 0); }
    void right() { move(1, 0); }

    /** The clock ran out. Same as a miss: show the answer, then unwrap. */
    void expire() {
        if (phase != Phase.TRIVIA) return;
        correct = false;
        timedOut = true;
        phase = Phase.GIFT;
    }

    void back() {
        closed = true;
        cancelSpin();
    }

    static String triviaLine(boolean right, String answer) {
        if (right) return "Yes! That's right.";
        return "Oh, so close! The answer is " + answer + ". Unwrap it anyway.";
    }

    static String timeoutLine(String answer) {
        return "Time's up! The answer is " + answer + ". Unwrap it anyway.";
    }

    static String giftLine(String name) { return name + " unwraps a gift."; }
}
