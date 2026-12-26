package io.github.local.aawazephonemap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ReplacementSpan;

/** Draws a label on a rounded background inside a line of text, so that it wraps with the text. */
final class BadgeSpan extends ReplacementSpan {
    private static final float TEXT_SCALE = 0.7f;

    private final int background;
    private final int foreground;
    private final float padding;

    private BadgeSpan(Context context) {
        background = context.getColor(R.color.notice);
        foreground = context.getColor(R.color.on_notice);
        padding = 8 * context.getResources().getDisplayMetrics().density;
    }

    static CharSequence badge(Context context, int text) {
        SpannableString label = new SpannableString(context.getString(text));
        label.setSpan(new BadgeSpan(context), 0, label.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return label;
    }

    @Override
    public int getSize(Paint paint, CharSequence text, int start, int end,
            Paint.FontMetricsInt metrics) {
        if (metrics != null) {
            paint.getFontMetricsInt(metrics);
        }
        return Math.round(scaled(paint).measureText(text, start, end) + 2 * padding);
    }

    @Override
    public void draw(Canvas canvas, CharSequence text, int start, int end, float x, int top,
            int baseline, int bottom, Paint paint) {
        Paint label = scaled(paint);
        float width = label.measureText(text, start, end) + 2 * padding;
        Paint.FontMetrics line = paint.getFontMetrics();
        Paint.FontMetrics own = label.getFontMetrics();
        float middle = baseline + (line.ascent + line.descent) / 2;
        float halfHeight = (own.descent - own.ascent) / 2 + padding / 4;
        label.setColor(background);
        canvas.drawRoundRect(x, middle - halfHeight, x + width, middle + halfHeight,
                padding, padding, label);
        label.setColor(foreground);
        canvas.drawText(text, start, end, x + padding,
                middle - (own.ascent + own.descent) / 2, label);
    }

    private static Paint scaled(Paint paint) {
        Paint label = new Paint(paint);
        label.setTextSize(paint.getTextSize() * TEXT_SCALE);
        return label;
    }
}
