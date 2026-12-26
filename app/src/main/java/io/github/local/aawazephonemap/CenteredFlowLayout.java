package io.github.local.aawazephonemap;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/** Puts its children in centered rows, and starts a new row when the next child does not fit. */
public final class CenteredFlowLayout extends ViewGroup {
    public CenteredFlowLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        measureChildren(widthSpec, heightSpec);
        int available = MeasureSpec.getSize(widthSpec);
        int height = 0;
        for (int start = 0; start < getChildCount(); start = rowEnd(start, available)) {
            height += rowHeight(start, rowEnd(start, available));
        }
        setMeasuredDimension(available, resolveSize(height, heightSpec));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int available = right - left;
        int y = 0;
        for (int start = 0; start < getChildCount(); ) {
            int end = rowEnd(start, available);
            int height = rowHeight(start, end);
            int x = (available - rowWidth(start, end)) / 2;
            for (int i = start; i < end; i++) {
                View child = getChildAt(i);
                int childTop = y + (height - child.getMeasuredHeight()) / 2;
                child.layout(x, childTop, x + child.getMeasuredWidth(),
                        childTop + child.getMeasuredHeight());
                x += child.getMeasuredWidth();
            }
            y += height;
            start = end;
        }
    }

    private int rowEnd(int start, int available) {
        int end = start + 1;
        while (end < getChildCount() && rowWidth(start, end + 1) <= available) {
            end++;
        }
        return end;
    }

    private int rowWidth(int start, int end) {
        int width = 0;
        for (int i = start; i < end; i++) {
            width += getChildAt(i).getMeasuredWidth();
        }
        return width;
    }

    private int rowHeight(int start, int end) {
        int height = 0;
        for (int i = start; i < end; i++) {
            height = Math.max(height, getChildAt(i).getMeasuredHeight());
        }
        return height;
    }
}
