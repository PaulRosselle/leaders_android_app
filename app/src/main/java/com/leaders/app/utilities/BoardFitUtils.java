package com.leaders.app.utilities;

public final class BoardFitUtils {
    public static final float MIN_VISIBLE_PORTRAIT_ROWS = 1.5f;
    public static final float MIN_BOARD_SCALE = 0.7f;

    private BoardFitUtils() {
        throw new AssertionError("Cannot instantiate utility class");
    }

    /**
     * Computes the board width that fits within the available height while respecting
     * the minimum allowed board scale.
     *
     * @param availableHeight the available height in pixels
     * @param fixedHeight the height in pixels reserved for components outside the board
     * @param heightPerWidth the board height-to-width ratio
     * @param fullWidth the board width in pixels when displayed at full scale
     * @return the computed board width in pixels, or {@code -1} if the full board width fits
     *         within the available height
     */
    public static int computeBoardWidth(int availableHeight, int fixedHeight,
                                        float heightPerWidth, int fullWidth) {
        int maxWidth = (int) ((availableHeight - fixedHeight) / heightPerWidth);
        if (maxWidth >= fullWidth) {
            return -1;
        }
        return Math.max(maxWidth, Math.round(fullWidth * MIN_BOARD_SCALE));
    }
}
