package com.subu.Helper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.appcompat.widget.AppCompatTextView;

/**
 * Custom TextView that can be dragged and edited
 */
public class DraggableTextView extends AppCompatTextView {
    public long lastClickTime = 0;
    private boolean isSelected = false;

    public DraggableTextView(Context context) {
        super(context);
        init();
    }

    public DraggableTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setPadding(16, 8, 16, 8);
        setClickable(true);
        setFocusable(true);
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (isSelected) {
            Paint paint = new Paint();
            paint.setColor(0xFF2196F3);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        }
    }
}
