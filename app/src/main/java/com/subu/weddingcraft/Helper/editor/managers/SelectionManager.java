package com.subu.weddingcraft.Helper.editor.managers;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import com.subu.weddingcraft.R;

/**
 * Manages the currently-selected canvas element and the floating toolbar
 * that appears above / below it.

 * The Activity owns the toolbar view; this manager simply coordinates
 * selection state and toolbar positioning so that logic lives in one place.
 */
public class SelectionManager {

    private View selectedElement = null;

    private final LinearLayout floatingToolbar;
    private final LinearLayout topToolbar;
    private final View canvas;

    public SelectionManager(LinearLayout floatingToolbar,
                            LinearLayout topToolbar,
                            View canvas) {
        this.floatingToolbar = floatingToolbar;
        this.topToolbar = topToolbar;
        this.canvas = canvas;

        floatingToolbar.setVisibility(View.GONE);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Public API
    // ─────────────────────────────────────────────────────────────────────────

    public View getSelected() {
        return selectedElement;
    }

    public boolean hasSelection() {
        return selectedElement != null;
    }

    /**
     * Selects the given element:
     *   – Clears any previous selection highlight
     *   – Applies selection_border drawable
     *   – Positions and shows the floating toolbar
     */
    public void select(View element) {
        clearHighlight();

        selectedElement = element;
        element.setBackgroundResource(R.drawable.selection_border);

        floatingToolbar.setVisibility(View.VISIBLE);
        positionToolbar(element);
    }

    /**
     * Clears selection and hides the floating toolbar.
     */
    public void deselect() {
        clearHighlight();
        selectedElement = null;
        floatingToolbar.setVisibility(View.GONE);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void clearHighlight() {
        if (selectedElement != null) {
            selectedElement.setBackground(null);
        }
    }

    private void positionToolbar(View element) {
        ViewGroup.LayoutParams lp = floatingToolbar.getLayoutParams();
        if (!(lp instanceof androidx.constraintlayout.widget.ConstraintLayout.LayoutParams)) return;

        androidx.constraintlayout.widget.ConstraintLayout.LayoutParams params =
                (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) lp;

        // Try to place toolbar ABOVE the element
        int desiredY = (int) (element.getY() + canvas.getY()
                - floatingToolbar.getHeight() - 200);

        // If that clips the top, place it BELOW instead
        if (desiredY < topToolbar.getHeight() + 20) {
            desiredY = (int) (element.getY() + canvas.getY()
                    + element.getHeight() + 20);
        }

        params.topMargin = desiredY;
        floatingToolbar.setLayoutParams(params);
    }
}