package app.familytv.launcher;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Who is on the wheel, whose turn is fair, and how many gifts each player has opened.
 *  Names are never hard-coded to a real family: an empty list becomes Player 1 and Player 2.
 *  The tally and the current round are plain text so they can live in the launcher's preferences. */
final class GiftRound {
    static final int MAX = 8;

    /** Saved names if the TV has any, otherwise the names from family.json. Pads to at least two placeholders. */
    static ArrayList<String> resolve(String saved, List<String> config) {
        ArrayList<String> own = parseList(saved);
        return names(own.isEmpty() ? config : own);
    }

    static ArrayList<String> parseList(String saved) {
        ArrayList<String> out = new ArrayList<>();
        if (saved == null || saved.trim().isEmpty()) return out;
        for (String line : saved.split("\n")) out.add(line);
        return out;
    }

    static ArrayList<String> names(List<String> src) {
        ArrayList<String> out = new ArrayList<>();
        if (src != null) for (String raw : src) {
            if (raw == null) continue;
            String s = raw.trim().replace("\n", " ").replace("\t", " ").replace("|", "/");
            if (s.isEmpty() || out.contains(s)) continue;
            if (s.length() > 18) s = s.substring(0, 18).trim();
            if (s.isEmpty() || out.contains(s)) continue;
            out.add(s);
            if (out.size() == MAX) break;
        }
        if (out.isEmpty()) { out.add("Player 1"); out.add("Player 2"); }
        else if (out.size() == 1) out.add(out.get(0).equals("Player 2") ? "Player 1" : "Player 2");
        return out;
    }

    static String join(List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) { if (i > 0) sb.append('\n'); sb.append(names.get(i)); }
        return sb.toString();
    }

    /** Index of the player the wheel should land on. Does not record the turn; commit() does, after the spin finishes. */
    static int pick(List<String> players, Set<String> been, boolean fair, Random rng) {
        if (players.isEmpty()) return 0;
        ArrayList<Integer> pool = new ArrayList<>();
        if (fair) for (int i = 0; i < players.size(); i++) if (!been.contains(players.get(i))) pool.add(i);
        if (pool.isEmpty()) for (int i = 0; i < players.size(); i++) pool.add(i);
        return pool.get(rng.nextInt(pool.size()));
    }

    /** Records a finished spin. In fair mode a full round clears before the next player is marked. */
    static void commit(Set<String> been, List<String> players, int index, boolean fair) {
        if (!fair || index < 0 || index >= players.size()) return;
        boolean full = true;
        for (String p : players) if (!been.contains(p)) { full = false; break; }
        if (full) been.clear();
        been.add(players.get(index));
    }

    static void prune(Set<String> been, Collection<String> players) { been.retainAll(players); }

    /** Cubic ease-out: fast at the start, a long settle at the end. t is 0..1. */
    static float easeOut(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        float u = 1f - t;
        return 1f - u * u * u;
    }

    /** Clockwise degrees that put segment {@code index} under a pointer fixed at 12 o'clock.
     *  Segment 0 is drawn from -90° (12 o'clock) and the slices proceed clockwise. {@code jitter}
     *  shifts the stop inside the slice so it does not always hit the exact middle. */
    static float restAngle(int index, int count, float jitter) {
        float sweep = 360f / count;
        float r = -(index + 0.5f) * sweep + jitter;
        r %= 360f;
        if (r < 0f) r += 360f;
        return r;
    }

    /** Clockwise degrees to add to {@code currentRotation} so the wheel lands on {@code index}, plus whole extra turns. */
    static float spinDelta(float currentRotation, int index, int count, float jitter, int extraSpins) {
        float startMod = currentRotation % 360f;
        if (startMod < 0f) startMod += 360f;
        float rest = restAngle(index, count, jitter);
        float delta = rest - startMod;
        if (delta < 0f) delta += 360f;
        return delta + extraSpins * 360f;
    }

    /** Which segment is under the 12 o'clock pointer at this clockwise rotation. */
    static int segmentAt(float rotation, int count) {
        if (count <= 0) return 0;
        float sweep = 360f / count;
        float r = rotation % 360f;
        if (r < 0f) r += 360f;
        float x = (-r / sweep) % count;
        if (x < 0f) x += count;
        return Math.floorMod(Math.round(x - 0.5f), count);
    }

    static String giftLabel(int n) { return n == 1 ? "1 gift" : n + " gifts"; }

    static final class Tally {
        final LinkedHashMap<String, Integer> counts = new LinkedHashMap<>();
        final LinkedHashSet<String> been = new LinkedHashSet<>();

        int get(String name) { Integer v = counts.get(name); return v == null ? 0 : v; }
        void bump(String name) { counts.put(name, get(name) + 1); }

        static Tally load(String countsText, String beenText) {
            Tally t = new Tally();
            if (countsText != null) for (String line : countsText.split("\n")) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                try { t.counts.put(line.substring(0, tab), Integer.parseInt(line.substring(tab + 1).trim())); }
                catch (NumberFormatException ignored) { /* a damaged line is skipped, not fatal */ }
            }
            if (beenText != null) for (String line : beenText.split("\n")) {
                String s = line.trim();
                if (!s.isEmpty()) t.been.add(s);
            }
            return t;
        }

        String countsText() {
            StringBuilder sb = new StringBuilder();
            for (String name : counts.keySet()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(name).append('\t').append(counts.get(name));
            }
            return sb.toString();
        }

        String beenText() {
            StringBuilder sb = new StringBuilder();
            for (String name : been) { if (sb.length() > 0) sb.append('\n'); sb.append(name); }
            return sb.toString();
        }
    }
}
