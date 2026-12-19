package dev.redclient;

/** Stacks the left-hand HUD panels so they never overlap. */
public final class HudLayout {
    private HudLayout() {}

    private static int leftY = 4;

    public static void reset() {
        leftY = 4;
    }

    /** Reserve space for the given number of text lines and return the y to start drawing at. */
    public static int take(int lines) {
        int y = leftY;
        leftY += lines * 10 + 3;
        return y;
    }
}
