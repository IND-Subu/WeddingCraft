package com.subu.weddingcraft.Helper.editor;

import android.graphics.Typeface;
import android.view.View;

/**
 * Represents an element on the canvas
 */
public class EditorElement {
    public String type; // "text", "emoji", "image"
    public View view;
    public float x, y;
    public float width, height;
    public int textColor;
    public float textSize;
    public String fontFamily;
    public String content;
    public Typeface typeface;

    public EditorElement(String type, View view) {
        this.type = type;
        this.view = view;
        updatePosition();
        updateProperties();
    }

    public void updatePosition() {
        this.x = view.getX();
        this.y = view.getY();
        this.width = view.getWidth();
        this.height = view.getHeight();
    }

    public void updateProperties() {
        if (view instanceof DraggableTextView) {
            DraggableTextView tv = (DraggableTextView) view;
            this.content = tv.getText().toString();
            this.textColor = tv.getCurrentTextColor();
            this.textSize = tv.getTextSize();
            this.typeface = tv.getTypeface();
        }
    }

    public void restorePosition() {
        view.setX(x);
        view.setY(y);
    }

    public void restoreProperties() {
        if (view instanceof DraggableTextView) {
            DraggableTextView tv = (DraggableTextView) view;
            tv.setText(content);
            tv.setTextColor(textColor);
            tv.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, textSize);
            if (typeface != null) {
                tv.setTypeface(typeface);
            }
        }
    }
}
