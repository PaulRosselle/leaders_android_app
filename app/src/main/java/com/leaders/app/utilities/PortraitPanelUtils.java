package com.leaders.app.utilities;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;

import com.leaders.app.enums.PortraitDisplayMode;
import com.leaders.app.views.portrait.PortraitView;

public final class PortraitPanelUtils {
    private PortraitPanelUtils() {
        throw new AssertionError("Cannot instantiate utility class");
    }

    /**
     * Computes the height required to display a row of portraits using the specified display mode.
     *
     * @param context the context used to create and measure the portrait view
     * @param rowWidthPx the available row width in pixels
     * @param portraitsPerGroup the number of portraits displayed in the row
     * @param spacingDp the horizontal spacing between portraits, in density-independent pixels
     * @param groupMarginTopDp the top margin of the portrait group, in density-independent pixels
     * @param groupMarginBottomDp the bottom margin of the portrait group, in density-independent pixels
     * @param displayMode the display mode used to determine portrait dimensions
     * @return the required row height in pixels, including the vertical group margins
     * @throws NullPointerException if {@code context} or {@code displayMode} is {@code null}
     */
    public static int computeRowHeight(@NonNull Context context, int rowWidthPx,
                                       int portraitsPerGroup, int spacingDp,
                                       int groupMarginTopDp, int groupMarginBottomDp,
                                       @NonNull PortraitDisplayMode displayMode) {
        float density = context.getResources().getDisplayMetrics().density;
        int spacingPx = (int) (spacingDp * density);
        int portraitWidth = (rowWidthPx - 2 * portraitsPerGroup * spacingPx) / portraitsPerGroup;

        PortraitView probe = new PortraitView(context, null);
        probe.setDisplayMode(displayMode);
        probe.measure(
                View.MeasureSpec.makeMeasureSpec(portraitWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        );
        return probe.getMeasuredHeight() + Math.round((groupMarginTopDp + groupMarginBottomDp) * density);
    }
}
