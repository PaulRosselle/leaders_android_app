package com.leaders.app.utilities;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ImageSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.NoSuchElementException;

public class SpannableUtils {
    private static final char IMAGE_PLACEHOLDER = '\uFFFC';

    private SpannableUtils() {
        throw new AssertionError("Cannot instantiate utility class");
    }

    public static Spannable getImageSpannable(@NonNull Context context, int stringResId,
                                              @NonNull List<ImageSpan> imageSpans) {
        final SpannableStringBuilder builder =
                new SpannableStringBuilder(context.getString(stringResId));

        int searchFrom = 0;
        for (int i = 0; i < imageSpans.size(); i++) {
            final int position = builder.toString().indexOf(IMAGE_PLACEHOLDER, searchFrom);
            if (position == -1) {
                throw new NoSuchElementException("Missing image placeholder #" + (i + 1) + " in string resource " + stringResId);
            }

            builder.setSpan(
                    imageSpans.get(i),
                    position,
                    position + 1,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            );
            searchFrom = position + 1;
        }

        if (builder.toString().indexOf(IMAGE_PLACEHOLDER, searchFrom) != -1) {
            throw new IllegalStateException("More image placeholders than spans in string resource " + stringResId);
        }

        return builder;
    }

    public static ImageSpan getImageSpan(@NonNull Context context, int imageResId, int width, int height) {
        final Drawable drawable = ContextCompat.getDrawable(context, imageResId);
        if (drawable == null) {
            throw new NoSuchElementException("No resource found for id=" + imageResId);
        }

        return getImageSpan(drawable, width, height);
    }

    public static ImageSpan getImageSpan(@NonNull Drawable drawable, int width, int height) {
        // Copie du drawable pour ne pas modifier les bounds d'une instance partagée
        final Drawable.ConstantState state = drawable.getConstantState();
        final Drawable copy = state != null ? state.newDrawable().mutate() : drawable;

        copy.setBounds(0, 0, width, height);
        return new CenteredImageSpan(copy);
    }

    private static class CenteredImageSpan extends ImageSpan {
        CenteredImageSpan(@NonNull Drawable drawable) {
            super(drawable, ImageSpan.ALIGN_BOTTOM);
        }

        @Override
        public int getSize(@NonNull Paint paint, CharSequence text, int start, int end,
                           @Nullable Paint.FontMetricsInt fontMetricsInt) {
            final Rect rect = getDrawable().getBounds();

            if (fontMetricsInt != null) {
                final Paint.FontMetricsInt pfm = paint.getFontMetricsInt();
                final int fontHeight = pfm.descent - pfm.ascent;
                final int centerY = pfm.ascent + fontHeight / 2;

                fontMetricsInt.ascent = centerY - rect.height() / 2;
                fontMetricsInt.top = fontMetricsInt.ascent;
                fontMetricsInt.bottom = centerY + rect.height() / 2;
                fontMetricsInt.descent = fontMetricsInt.bottom;
            }
            return rect.right;
        }

        @Override
        public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end,
                         float x, int top, int y, int bottom, @NonNull Paint paint) {
            final Drawable drawable = getDrawable();
            final Paint.FontMetricsInt pfm = paint.getFontMetricsInt();
            final int centerY = y + pfm.descent - (pfm.descent - pfm.ascent) / 2;
            final int translationY = centerY - drawable.getBounds().height() / 2;

            canvas.save();
            canvas.translate(x, translationY);
            drawable.draw(canvas);
            canvas.restore();
        }
    }
}