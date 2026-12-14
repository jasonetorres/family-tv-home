package app.familytv.launcher;

/** One frame of the gift show. The view fills this in; {@link GiftStage} paints it. */
final class GiftScene {
    static final int READY = 0, SPIN = 1, TRIVIA = 2, GIFT = 3;
    int w, h;
    String[] names = new String[0];
    int[] gifts = new int[0];
    double[] weight = new double[0];
    GiftOdds.Wheel wheel;
    int phase = READY;
    float rotation, flap, slam, lid;
    int landed = -1, wedge = -1;
    float countdown = GiftOdds.COUNTDOWN;
    boolean board, showAnswer, correct, timedOut, hubHot;
    String question = "";
    String[] choices = {"", "", "", ""};
    int answer, focus;
    float time, spinSpeed;
    float burstAge = -1;
    int burstSeed;
    String banner = "";
}
