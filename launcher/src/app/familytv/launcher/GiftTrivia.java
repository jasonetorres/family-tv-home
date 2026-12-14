package app.familytv.launcher;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Kid-friendly Christmas and winter questions. A session set skips any question already asked
 *  until that difficulty is used up, then the used ones for that difficulty start over. */
final class GiftTrivia {
    /** Questions already shown while this process is alive. Closing the spinner does not clear it. */
    static final Set<Integer> sessionUsed = new HashSet<>();

    static final class Q {
        final int id;
        final String difficulty, prompt, answerText;
        final String[] choices;
        final int answer;
        Q(int id, String difficulty, String prompt, String[] choices, int answer) {
            this.id = id; this.difficulty = difficulty; this.prompt = prompt;
            this.choices = choices; this.answer = answer; this.answerText = choices[answer];
        }
    }

    static ArrayList<Q> parse(String text) {
        ArrayList<Q> out = new ArrayList<>();
        if (text == null) return out;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] p = line.split("\\|", -1);
            if (p.length != 7) continue;
            String level = p[0].trim(), prompt = p[1].trim();
            String[] choices = {p[2].trim(), p[3].trim(), p[4].trim(), p[5].trim()};
            int answer;
            try { answer = Integer.parseInt(p[6].trim()); } catch (NumberFormatException e) { continue; }
            if (!level.equals("easy") && !level.equals("medium")) continue;
            if (prompt.isEmpty() || answer < 0 || answer > 3) continue;
            boolean blank = false, dup = false;
            for (int i = 0; i < 4; i++) {
                if (choices[i].isEmpty()) blank = true;
                for (int j = 0; j < i; j++) if (choices[i].equals(choices[j])) dup = true;
            }
            if (blank || dup) continue;
            out.add(new Q(out.size(), level, prompt, choices, answer));
        }
        return out;
    }

    static boolean matches(Q q, String level) {
        return level == null || level.equals("mixed") || level.equals("both") || level.equals(q.difficulty);
    }

    /** Next question for this difficulty, shuffled so the right answer is not always first. Null if the bank is empty. */
    static Q next(List<Q> bank, String level, Set<Integer> used, Random rng) {
        if (bank.isEmpty()) return null;
        ArrayList<Integer> pool = pool(bank, level, used);
        if (pool.isEmpty()) {
            for (int i = 0; i < bank.size(); i++) if (matches(bank.get(i), level)) used.remove(bank.get(i).id);
            pool = pool(bank, level, used);
        }
        if (pool.isEmpty()) return null;
        Q q = bank.get(pool.get(rng.nextInt(pool.size())));
        used.add(q.id);
        return present(q, rng);
    }

    private static ArrayList<Integer> pool(List<Q> bank, String level, Set<Integer> used) {
        ArrayList<Integer> pool = new ArrayList<>();
        for (int i = 0; i < bank.size(); i++) if (matches(bank.get(i), level) && !used.contains(bank.get(i).id)) pool.add(i);
        return pool;
    }

    static Q present(Q q, Random rng) {
        int[] order = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) { int j = rng.nextInt(i + 1); int s = order[i]; order[i] = order[j]; order[j] = s; }
        String[] choices = new String[4];
        int answer = 0;
        for (int i = 0; i < 4; i++) {
            choices[i] = q.choices[order[i]];
            if (order[i] == q.answer) answer = i;
        }
        return new Q(q.id, q.difficulty, q.prompt, choices, answer);
    }
}
