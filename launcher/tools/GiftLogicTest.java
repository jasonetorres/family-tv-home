package app.familytv.launcher;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Desktop check for the gift wheel, fair turns, and trivia. No Android runtime.
 *  The spinner's OK / Up / Down / Back keys call GiftPlay; this drives those same calls. */
public final class GiftLogicTest {
    static int failures;

    public static void main(String[] args) throws Exception {
        Path bankPath = Path.of(args.length > 0 ? args[0] : "res/raw/gift_trivia.txt");
        names();
        fairAndRandom();
        angles();
        ease();
        dpad(GiftTrivia.parse(Files.readString(bankPath)));
        trivia(Files.readString(bankPath));
        if (failures > 0) {
            System.err.println(failures + " failure(s)");
            System.exit(1);
        }
        System.out.println("gift logic ok");
    }

    static void names() {
        ArrayList<String> fallback = GiftRound.resolve("", null);
        check(fallback.equals(Arrays.asList("Player 1", "Player 2")), "empty defaults to Player 1 and Player 2");
        ArrayList<String> one = GiftRound.names(Arrays.asList("Player 1"));
        check(one.equals(Arrays.asList("Player 1", "Player 2")), "a single name is padded");
        List<String> config = Arrays.asList("Player 1", "Player 2", "Player 3", "Player 4");
        check(GiftRound.resolve("", config).equals(config), "config names are used when the TV has none");
        check(GiftRound.resolve("Player A\nPlayer A\n  \nPlayer B", config).equals(Arrays.asList("Player A", "Player B")), "saved names win, blanks and duplicates drop");
        ArrayList<String> many = new ArrayList<>();
        for (int i = 0; i < 12; i++) many.add("Player " + (i + 1));
        check(GiftRound.names(many).size() == 8, "at most 8 players");
        check(GiftRound.names(Arrays.asList("Player 1", "Player 2")).get(0).equals("Player 1"), "placeholders round-trip");
    }

    static void fairAndRandom() {
        double[] even = {1, 1, 1, 1};
        int[] taken = new int[4];
        int[] last = {-1};
        Random rng = new Random(4);
        for (int round = 0; round < 6; round++) {
            boolean[] seen = new boolean[4];
            int prev = last[0];
            for (int i = 0; i < 4; i++) {
                int index = GiftOdds.pickFair(even, taken, last, rng);
                check(!seen[index], "equal fair round " + round + " repeated a player");
                check(index != prev, "equal fair picked the same player twice in a row");
                seen[index] = true;
                prev = index;
            }
        }
        double[] w = {32, 28, 20, 20};
        int n = 12000;
        int[] randomHits = new int[4];
        rng = new Random(11);
        int prev = -1;
        boolean randomRepeat = false;
        for (int i = 0; i < n; i++) {
            int p = GiftOdds.pickRandom(w, rng);
            if (p == prev) randomRepeat = true;
            prev = p;
            randomHits[p]++;
        }
        check(randomRepeat, "pure random can pick the same player twice in a row");
        closeEnough(randomHits, w, n, 0.02, "random");
        int[] fairTaken = new int[4];
        int[] fairLast = {-1};
        int[] fairHits = new int[4];
        int[] gap = new int[4], maxGap = new int[4];
        int streak = 0, maxStreak = 1, previous = -1;
        for (int i = 0; i < n; i++) {
            int p = GiftOdds.pickFair(w, fairTaken, fairLast, rng);
            fairHits[p]++;
            streak = p == previous ? streak + 1 : 1;
            if (streak > maxStreak) maxStreak = streak;
            previous = p;
            for (int k = 0; k < 4; k++) {
                if (k == p) { if (gap[k] > maxGap[k]) maxGap[k] = gap[k]; gap[k] = 0; }
                else gap[k]++;
            }
        }
        closeEnough(fairHits, w, n, 0.025, "fair");
        check(maxStreak <= 2, "fair mode streak was " + maxStreak);
        for (int k = 0; k < 4; k++) check(maxGap[k] <= 14, "player " + k + " waited " + maxGap[k] + " spins");
        GiftOdds.Wheel wheel = GiftOdds.wheel(w);
        float heavy = 0, light = 0;
        for (int i = 0; i < wheel.count; i++) {
            if (wheel.owner[i] == 0) heavy += wheel.sweep[i];
            if (wheel.owner[i] == 2) light += wheel.sweep[i];
        }
        check(heavy > light * 1.4f, "heavier player gets a bigger slice");
        check(wheel.count == 8, "four players draw eight slices");
        for (int i = 0; i < wheel.count; i++) check(wheel.owner[i] != wheel.owner[(i + 1) % wheel.count], "adjacent slices are the same player");
        float jitter = 0.2f;
        int wedge = wheel.wedgeFor(0, new Random(1));
        float end = 15f + wheel.spinDelta(15f, wedge, jitter, 6);
        check(wheel.at(end) == wedge && wheel.owner[wheel.at(end)] == 0, "weighted spin lands on that player");
        GiftOdds.Roster parsed = GiftOdds.parseConfig("[{\"name\":\"Player 1\",\"weight\":32},{\"name\":\"Player 2\",\"weight\":28},{\"name\":\"Player 3\",\"weight\":20},{\"name\":\"Player 4\",\"weight\":20}]");
        check(parsed.names.size() == 4 && Math.abs(parsed.weight[0] - 32) < 0.01 && Math.abs(parsed.weight[3] - 20) < 0.01, "object config");
        GiftOdds.Roster plain = GiftOdds.parseConfig("[\"Player 1\", \"Player 2\"]");
        check(plain.names.size() == 2 && plain.weight[0] == 1 && plain.weight[1] == 1, "string config stays weight 1");
        GiftOdds.Roster saved = GiftOdds.resolve("Player 1\nPlayer 2", "3\n1", "[\"Player 9\"]");
        check(saved.names.get(0).equals("Player 1") && Math.abs(saved.weight[0] - 3) < 0.01, "saved names win");
        check(Math.abs(GiftOdds.drama(0f)) < 1e-6 && Math.abs(GiftOdds.drama(1f) - 1f) < 1e-4, "drama ends on the wedge");
        float peak = 0;
        for (int i = 0; i <= 100; i++) peak = Math.max(peak, GiftOdds.drama(i / 100f));
        check(peak > 1.005f, "drama has a near-miss");
    }

    static void closeEnough(int[] hits, double[] weight, int n, double tol, String mode) {
        double sum = 0;
        for (double w : weight) sum += w;
        for (int i = 0; i < hits.length; i++) {
            double share = hits[i] / (double) n;
            double want = weight[i] / sum;
            check(Math.abs(share - want) <= tol, mode + " share " + i + " was " + share + " wanted " + want);
        }
    }

    static void angles() {
        for (int count = 2; count <= 8; count++) {
            float sweep = 360f / count;
            for (int index = 0; index < count; index++) {
                for (float jitter : new float[]{-0.4f * sweep, 0f, 0.4f * sweep}) {
                    float rest = GiftRound.restAngle(index, count, jitter);
                    check(GiftRound.segmentAt(rest, count) == index, "rest angle count " + count + " index " + index);
                    for (float current : new float[]{0f, 10f, 350f, 800f, -20f}) {
                        float end = current + GiftRound.spinDelta(current, index, count, jitter, 6);
                        check(GiftRound.segmentAt(end, count) == index, "spin lands count " + count + " from " + current);
                    }
                }
            }
        }
    }

    static void ease() {
        check(GiftRound.easeOut(0f) == 0f && GiftRound.easeOut(1f) == 1f, "ease-out endpoints");
        check(GiftRound.easeOut(0.5f) > 0.75f, "ease-out is fast early");
        float prev = -1f;
        for (int i = 0; i <= 20; i++) {
            float v = GiftRound.easeOut(i / 20f);
            check(v >= prev, "ease-out monotonic");
            prev = v;
        }
    }

    static void dpad(ArrayList<GiftTrivia.Q> bank) {
        List<String> players = Arrays.asList("Player 1", "Player 2");
        GiftRound.Tally tally = new GiftRound.Tally();
        GiftPlay play = new GiftPlay();
        GiftOdds.Table odds = new GiftOdds.Table(new double[]{1, 1}, new int[]{0, 0}, -1);
        Random rng = new Random(9);
        check(play.ok(players, odds, true, 0, rng), "OK starts a spin");
        int first = play.landed;
        check(play.phase == GiftPlay.Phase.SPIN, "phase is spinning");
        check(!play.ok(players, odds, true, 0, rng), "OK during a spin does not pick again");
        check(play.landed == first, "the landing stays put");
        GiftTrivia.Q q = GiftTrivia.present(bank.get(0), new Random(1));
        check(play.finishSpin(true, true, tally.been, players, true, tally), "landing awards the gift");
        check(tally.get(players.get(first)) == 1, "tally counts the landing");
        check(play.phase == GiftPlay.Phase.TRIVIA, "trivia follows the wheel");
        play.focus = 0;
        play.down();
        check(play.focus == 2, "Down moves to the tile below");
        play.right();
        check(play.focus == 3, "Right moves across the row");
        play.up();
        check(play.focus == 1, "Up moves to the tile above");
        int wrong = q.answer == 1 ? 0 : 1;
        play.focus = wrong;
        play.ok(players, odds, true, q.answer, rng);
        check(!play.correct && play.phase == GiftPlay.Phase.GIFT, "a miss still unwraps");
        check(GiftPlay.triviaLine(false, q.answerText).contains("Unwrap it anyway"), "a miss is kind");
        check(GiftPlay.triviaLine(true, q.answerText).startsWith("Yes"), "a hit celebrates");
        play.ok(players, odds, true, 0, rng);
        check(play.phase == GiftPlay.Phase.READY, "OK after the gift is the next turn");

        GiftPlay spin = new GiftPlay();
        spin.ok(players, new GiftOdds.Table(new double[]{1, 1}, new int[]{0, 0}, -1), true, 0, rng);
        spin.back();
        check(spin.closed && spin.phase == GiftPlay.Phase.READY && !spin.awarded, "Back during a spin awards nothing");

        GiftPlay plain = new GiftPlay();
        GiftRound.Tally plainTally = new GiftRound.Tally();
        plain.ok(players, new GiftOdds.Table(new double[]{1, 1}, new int[]{0, 0}, -1), true, 0, rng);
        plain.finishSpin(false, false, plainTally.been, players, true, plainTally);
        check(plain.phase == GiftPlay.Phase.GIFT, "trivia off skips the question");

        GiftPlay clock = new GiftPlay();
        clock.phase = GiftPlay.Phase.TRIVIA;
        clock.expire();
        check(clock.timedOut && clock.phase == GiftPlay.Phase.GIFT, "a timeout still unwraps");
        check(GiftPlay.timeoutLine("Summer").contains("Unwrap it anyway"), "a timeout is kind");
    }

    static void trivia(String text) {
        ArrayList<GiftTrivia.Q> bank = GiftTrivia.parse(text);
        int easy = 0, medium = 0;
        Set<String> prompts = new HashSet<>();
        for (GiftTrivia.Q q : bank) {
            if (q.difficulty.equals("easy")) easy++;
            if (q.difficulty.equals("medium")) medium++;
            check(prompts.add(q.prompt), "duplicate question: " + q.prompt);
            String blob = (q.prompt + " " + String.join(" ", q.choices)).toLowerCase();
            for (String banned : new String[]{"jesus", "bible", "nativity", "naughty"}) {
                check(!blob.contains(banned), "unexpected wording in: " + q.prompt);
            }
        }
        check(bank.size() >= 60, "need at least 60 questions, got " + bank.size());
        check(easy >= 24 && medium >= 24, "need easy and medium banks, got " + easy + " / " + medium);
        int lines = 0;
        for (String line : text.split("\n")) {
            String t = line.trim();
            if (!t.isEmpty() && !t.startsWith("#")) lines++;
        }
        check(bank.size() == lines, "every question line parsed (" + bank.size() + " vs " + lines + ")");

        HashSet<Integer> used = new HashSet<>();
        Random rng = new Random(3);
        HashSet<Integer> seen = new HashSet<>();
        for (int i = 0; i < easy; i++) {
            GiftTrivia.Q q = GiftTrivia.next(bank, "easy", used, rng);
            check(q != null && q.difficulty.equals("easy"), "easy filter");
            check(seen.add(q.id), "easy question repeated inside a session");
            check(q.choices[q.answer].equals(q.answerText), "shuffled answer still matches");
        }
        GiftTrivia.Q again = GiftTrivia.next(bank, "easy", used, rng);
        check(again != null && again.difficulty.equals("easy"), "the easy bank starts over when it is used up");
        GiftTrivia.sessionUsed.clear();
    }

    static void check(boolean ok, String message) {
        if (!ok) { failures++; System.err.println("FAIL " + message); }
    }
}
