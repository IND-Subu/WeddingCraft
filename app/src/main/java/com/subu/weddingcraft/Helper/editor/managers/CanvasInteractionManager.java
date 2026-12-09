package com.subu.weddingcraft.Helper.editor.managers;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.subu.weddingcraft.Helper.editor.DraggableTextView;
import com.subu.weddingcraft.Helper.editor.EditorElement;

/**
 * Encapsulates all touch-interaction helpers for canvas elements:
 * – Dragging
 * – Mirroring / rotating
 * – Duplicate
 * – Bring-to-front
 * <p>
 * The Activity wires these up by calling the public methods, keeping
 * the activity lean and focused on coordination.
 */
public class CanvasInteractionManager {

    private final Context context;
    private final FrameLayout canvas;
    private final FoldDesignManager foldDesignManager;
    private final UndoRedoManager undoRedoManager;
    private final ElementSelectListener selectListener;
    public CanvasInteractionManager(Context context,
                                    FrameLayout canvas,
                                    FoldDesignManager foldDesignManager,
                                    UndoRedoManager undoRedoManager,
                                    ElementSelectListener selectListener) {
        this.context = context;
        this.canvas = canvas;
        this.foldDesignManager = foldDesignManager;
        this.undoRedoManager = undoRedoManager;
        this.selectListener = selectListener;
    }

    /**
     * Attaches a touch listener that lets the view be dragged within the canvas.
     * A tap (< 10 px movement) is forwarded as a click so selection still works.
     */
    @SuppressLint("ClickableViewAccessibility")
    public void makeDraggable(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            private float dX, dY, startX, startY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {

                    case MotionEvent.ACTION_DOWN:
                        dX = v.getX() - event.getRawX();
                        dY = v.getY() - event.getRawY();
                        startX = v.getX();
                        startY = v.getY();
                        selectListener.onSelect(v);
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float newX = event.getRawX() + dX;
                        float newY = event.getRawY() + dY;

                        if (canvas.getWidth() > 0 && canvas.getHeight() > 0
                                && v.getWidth() > 0 && v.getHeight() > 0) {
                            newX = Math.max(0, Math.min(newX, canvas.getWidth() - v.getWidth()));
                            newY = Math.max(0, Math.min(newY, canvas.getHeight() - v.getHeight()));
                            v.setX(newX);
                            v.setY(newY);
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (Math.abs(v.getX() - startX) < 10
                                && Math.abs(v.getY() - startY) < 10) {
                            v.performClick();
                        }
                        return true;
                }
                return false;
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Drag
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Flips the element horizontally (mirrors it).
     * Called from the toolbar "rotate" button.
     */
    public void mirrorHorizontally(View view) {
        if (view == null) return;
        view.setScaleX(-view.getScaleX());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Mirror / rotate
    // ─────────────────────────────────────────────────────────────────────────

    public void bringToFront(View view) {
        if (view != null) view.bringToFront();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Bring to front
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Duplicates the given view, adds it to the canvas, and registers it
     * with the fold design and undo stacks.
     *
     * @param original    The view to duplicate (TextView or ImageView).
     * @param currentFold The active fold key.
     */
    public void duplicate(View original, String currentFold) {
        if (original == null) return;

        View duplicate = createDuplicate(original);
        if (duplicate == null) return;

        // Position offset so the copy is visibly distinct
        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(original.getWidth(), original.getHeight());
        params.leftMargin = (int) original.getX() + 30;
        params.topMargin = (int) original.getY() + 30;
        duplicate.setLayoutParams(params);

        duplicate.setRotation(original.getRotation());
        duplicate.setScaleX(original.getScaleX());
        duplicate.setScaleY(original.getScaleY());

        makeDraggable(duplicate);
        duplicate.setOnClickListener(selectListener::onSelect);

        canvas.addView(duplicate);

        String type = (original instanceof ImageView) ? "image" : "text";
        EditorElement element = new EditorElement(type, duplicate);

        foldDesignManager.addElement(currentFold, element);

        undoRedoManager.push(currentFold,
                new UndoRedoManager.AddElementAction(
                        element, foldDesignManager, currentFold, canvas));

        selectListener.onSelect(duplicate);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Duplicate
    // ─────────────────────────────────────────────────────────────────────────

    private View createDuplicate(View original) {
        if (original instanceof DraggableTextView) {
            DraggableTextView src = (DraggableTextView) original;
            DraggableTextView copy = new DraggableTextView(context);
            copy.setText(src.getText());
            copy.setTextSize(TypedValue.COMPLEX_UNIT_PX, src.getTextSize());
            copy.setTextColor(src.getCurrentTextColor());
            copy.setTypeface(src.getTypeface());
            copy.setShadowLayer(4, 2, 2, Color.BLACK);
            return copy;
        }

        if (original instanceof ImageView) {
            ImageView src = (ImageView) original;
            ImageView copy = new ImageView(context);
            copy.setImageDrawable(src.getDrawable());
            copy.setScaleType(src.getScaleType());
            return copy;
        }

        return null;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────────────

    public interface ElementSelectListener {
        void onSelect(View view);
    }
}