package app.familytv.launcher;

import java.util.ArrayList;
import java.util.Random;

/** Player odds and the wheel that shows them. Weights are relative: 32, 28, 20 and 20 is the same idea as 32%.
 *  A plain name list means every weight is 1. Fair turns follow the weights without long waits or back-to-back
 *  picks, unless one player is the only one the balance still owes a turn. */
final class GiftOdds {
    static final double[] PRESET = {1, 2, 3, 5};
    static final String[] PRESET_NAME = {"Low", "Normal", "High", "Extra"};

    static double clamp(double w) { return w > 0 && !Double.isNaN(w) && !Double.isInfinite(w) ? w : 1; }

    static String oddsLabel(double w, double sum) {
        for (int i = 0; i < PRESET.length; i++) if (Math.abs(w - PRESET[i]) < 0.05) return PRESET_NAME[i];
        if (sum <= 0) return "1";
        return Math.round(100.0 * w / sum) + "%";
    }

    /** Left or right on the remote. A custom weight snaps to the end of the Low–Extra row, then steps along it. */
    static double stepOdds(double w, int dir) {
        int on = -1;
        for (int i = 0; i < PRESET.length; i++) if (Math.abs(w - PRESET[i]) < 0.05) on = i;
        if (on < 0) return dir > 0 ? PRESET[0] : PRESET[PRESET.length - 1];
        int i = on + dir;
        if (i < 0) i = 0;
        if (i >= PRESET.length) i = PRESET.length - 1;
        return PRESET[i];
    }

    /** Fair-turn balance kept with the roster. {@code last} is -1 until someone has been picked. */
    static final class Table {
        final double[] weight;
        final int[] taken;
        int last = -1;
        Table(double[] weight, int[] taken, int last) {
            this.weight = weight;
            this.taken = taken;
            this.last = last;
        }
        int pick(boolean fair, Random rng) {
            if (!fair) {
                int c = pickRandom(weight, rng);
                last = c;
                return c;
            }
            int[] box = {last};
            int c = pickFair(weight, taken, box, rng);
            last = box[0];
            return c;
        }
    }

    static final class Roster {
        final ArrayList<String> names;
        final double[] weight;
        Roster(ArrayList<String> names, double[] weight) { this.names = names; this.weight = weight; }
        double sum() { double s = 0; for (double w : weight) s += w; return s; }
    }

    /** Names saved on the TV win. Otherwise the config text (a JSON array of strings or {name, weight} objects). */
    static Roster resolve(String savedNames, String savedWeights, String configJson) {
        if (savedNames != null && !savedNames.trim().isEmpty()) {
            String[] lines = savedNames.split("\n");
            String[] nums = savedWeights == null ? new String[0] : savedWeights.split("\n");
            ArrayList<String> names = new ArrayList<>();
            ArrayList<Double> weights = new ArrayList<>();
            for (int i = 0; i < lines.length; i++) {
                String n = lines[i] == null ? "" : lines[i].trim();
                if (n.isEmpty()) continue;
                double w = 1;
                if (i < nums.length && !nums[i].trim().isEmpty()) {
                    try { w = Double.parseDouble(nums[i].trim()); } catch (NumberFormatException ignored) { w = 1; }
                }
                names.add(n);
                weights.add(w);
            }
            return finish(names, weights);
        }
        return parseConfig(configJson);
    }

    static Roster parseConfig(String json) {
        ArrayList<String> names = new ArrayList<>();
        ArrayList<Double> weights = new ArrayList<>();
        if (json != null && json.contains("{")) {
            int i = 0;
            while (i < json.length()) {
                int key = json.indexOf("\"name\"", i);
                if (key < 0) break;
                int q1 = json.indexOf('"', json.indexOf(':', key) + 1);
                int q2 = q1 < 0 ? -1 : json.indexOf('"', q1 + 1);
                if (q1 < 0 || q2 < 0) break;
                String name = json.substring(q1 + 1, q2);
                double w = 1;
                int next = json.indexOf("\"name\"", q2 + 1);
                int wk = json.indexOf("\"weight\"", q2);
                if (wk >= 0 && (next < 0 || wk < next)) {
                    int c = json.indexOf(':', wk);
                    int j = c + 1;
                    while (j < json.length() && (json.charAt(j) == ' ' || json.charAt(j) == '\t')) j++;
                    int k = j;
                    while (k < json.length() && "0123456789.-".indexOf(json.charAt(k)) >= 0) k++;
                    try { w = Double.parseDouble(json.substring(j, k)); } catch (RuntimeException ignored) { w = 1; }
                }
                if (!name.isEmpty()) { names.add(name); weights.add(w); }
                i = q2 + 1;
            }
        } else if (json != null) {
            int i = 0;
            while (i < json.length()) {
                int q1 = json.indexOf('"', i);
                if (q1 < 0) break;
                int q2 = json.indexOf('"', q1 + 1);
                if (q2 < 0) break;
                String name = json.substring(q1 + 1, q2);
                if (!name.equals("name") && !name.equals("weight") && !name.isEmpty()) {
                    names.add(name);
                    weights.add(1.0);
                }
                i = q2 + 1;
            }
        }
        return finish(names, weights);
    }

    private static Roster finish(ArrayList<String> names, ArrayList<Double> weights) {
        ArrayList<String> raw = new ArrayList<>();
        for (String n : names) raw.add(n);
        ArrayList<String> clean = GiftRound.names(raw);
        double[] w = new double[clean.size()];
        for (int i = 0; i < clean.size(); i++) {
            int at = names.indexOf(clean.get(i));
            w[i] = at >= 0 && at < weights.size() ? clamp(weights.get(at)) : 1;
        }
        return new Roster(clean, w);
    }

    static String joinWeights(double[] weight) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < weight.length; i++) {
            if (i > 0) sb.append('\n');
            double w = weight[i];
            sb.append(Math.abs(w - Math.rint(w)) < 0.001 ? Long.toString(Math.round(w)) : Double.toString(w));
        }
        return sb.toString();
    }

    /** Proportional pick. Repeats are allowed; this is the pure-random mode. */
    static int pickRandom(double[] weight, Random rng) {
        double sum = 0;
        for (double w : weight) sum += w;
        double x = rng.nextDouble() * sum, acc = 0;
        for (int i = 0; i < weight.length; i++) {
            acc += weight[i];
            if (x < acc) return i;
        }
        return weight.length - 1;
    }

    /** Weighted fair share. Updates {@code taken} and {@code last[0]}. */
    static int pickFair(double[] weight, int[] taken, int[] lastBox, Random rng) {
        int n = weight.length;
        double sumW = 0;
        int t = 0;
        for (int i = 0; i < n; i++) { sumW += weight[i]; t += taken[i]; }
        int last = lastBox == null || lastBox.length == 0 ? -1 : lastBox[0];
        double best = -1e18;
        int[] ties = new int[n];
        int nt = 0;
        for (int i = 0; i < n; i++) {
            if (n > 1 && i == last) continue;
            double debt = (t + 1) * weight[i] / sumW - taken[i];
            if (nt == 0 || debt > best + 1e-6) { best = debt; nt = 0; ties[nt++] = i; }
            else if (debt >= best - 1e-6) ties[nt++] = i;
        }
        int choice = ties[rng.nextInt(Math.max(1, nt))];
        if (n > 1 && last >= 0 && last < n) {
            double lastDebt = (t + 1) * weight[last] / sumW - taken[last];
            if (lastDebt > best + 0.55) choice = last;
        }
        taken[choice]++;
        if (lastBox != null && lastBox.length > 0) lastBox[0] = choice;
        return choice;
    }

    static int[] loadTaken(String text, ArrayList<String> names) {
        int[] taken = new int[names.size()];
        if (text == null) return taken;
        for (String line : text.split("\n")) {
            int tab = line.indexOf('\t');
            if (tab <= 0) continue;
            int at = names.indexOf(line.substring(0, tab));
            if (at < 0) continue;
            try { taken[at] = Integer.parseInt(line.substring(tab + 1).trim()); } catch (NumberFormatException ignored) { /* skip */ }
        }
        return taken;
    }

    static String saveTaken(ArrayList<String> names, int[] taken) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(names.get(i)).append('\t').append(taken[i]);
        }
        return sb.toString();
    }

    /** Wind-up, fast spin, long settle, and a small overshoot that ends exactly on the winning wedge. */
    static float drama(float t) {
        if (t <= 0f) return 0f;
        if (t >= 1f) return 1f;
        if (t < 0.08f) return -0.015f * (float) Math.sin((t / 0.08f) * Math.PI);
        float u = (t - 0.08f) / 0.92f;
        float eased = 1f - (float) Math.pow(1f - u, 3.2);
        float bump = u > 0.84f ? 0.02f * (float) Math.sin(((u - 0.84f) / 0.16f) * Math.PI) : 0f;
        return eased + bump;
    }

    static final class Wheel {
        final int[] owner;
        final float[] sweep;
        final int count;
        Wheel(int[] owner, float[] sweep) { this.owner = owner; this.sweep = sweep; this.count = owner.length; }

        int wedgeFor(int player, Random rng) {
            int pick = 0, hits = 0;
            for (int i = 0; i < count; i++) if (owner[i] == player) {
                hits++;
                if (rng.nextInt(hits) == 0) pick = i;
            }
            return pick;
        }

        /** Jitter is -1..1 and stays inside the wedge. 0 is the middle. */
        float rest(int wedge, float jitter) {
            float start = 0;
            for (int i = 0; i < wedge; i++) start += sweep[i];
            float center = start + sweep[wedge] * (0.5f + jitter * 0.32f);
            float r = -center;
            r %= 360f;
            if (r < 0f) r += 360f;
            return r;
        }

        int at(float rotation) {
            float r = rotation % 360f;
            if (r < 0f) r += 360f;
            float pos = (-r) % 360f;
            if (pos < 0f) pos += 360f;
            float acc = 0;
            for (int i = 0; i < count; i++) {
                acc += sweep[i];
                if (pos < acc - 0.02f || i == count - 1) return i;
            }
            return 0;
        }

        float spinDelta(float current, int wedge, float jitter, int extraSpins) {
            float rest = rest(wedge, jitter);
            float start = current % 360f;
            if (start < 0f) start += 360f;
            float delta = rest - start;
            if (delta < 0f) delta += 360f;
            return delta + extraSpins * 360f;
        }
    }

    /** Equal odds repeat into 8–12 matching wedges. Unequal odds are one wedge each, sized by weight. */
    static Wheel wheel(double[] weight) {
        int n = weight.length;
        double sum = 0, first = n > 0 ? weight[0] : 1;
        boolean equal = true;
        for (double w : weight) { sum += w; if (Math.abs(w - first) > 1e-3) equal = false; }
        if (sum <= 0) sum = 1;
        if (equal && n > 0 && n < 8) {
            int total = n;
            for (int t = 8; t <= 12; t++) if (t % n == 0) { total = t; break; }
            int[] owner = new int[total];
            float[] sweep = new float[total];
            float each = 360f / total;
            for (int i = 0; i < total; i++) { owner[i] = i % n; sweep[i] = each; }
            return new Wheel(owner, sweep);
        }
        int[] owner = new int[Math.max(1, n)];
        float[] sweep = new float[Math.max(1, n)];
        float acc = 0;
        for (int i = 0; i < n; i++) {
            owner[i] = i;
            sweep[i] = (float) (360.0 * weight[i] / sum);
            acc += sweep[i];
        }
        if (n > 0) sweep[n - 1] += 360f - acc;
        return new Wheel(owner, sweep);
    }

    static final int COUNTDOWN = 20;
}
