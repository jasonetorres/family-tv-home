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

    /** OK or Enter. Returns true when a spin should start. */
    boolean ok(List<String> players, Set<String> been, boolean fair, int answerIndex, Random rng) {
        if (closed || players.isEmpty()) return false;
        if (phase == Phase.READY) {
            landed = GiftRound.pick(players, been, fair, rng);
            awarded = false;
            correct = false;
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

    void up() { if (phase == Phase.TRIVIA) focus = Math.max(0, focus - 1); }

    void down(int choices) { if (phase == Phase.TRIVIA) focus = Math.min(choices - 1, focus + 1); }

    void back() {
        closed = true;
        cancelSpin();
    }

    static String triviaLine(boolean right, String answer) {
        if (right) return "Yes! That's right.";
        return "Not quite. The answer is " + answer + ". Unwrap it anyway.";
    }

    static String giftLine(String name) { return name + " unwraps a gift."; }
}
