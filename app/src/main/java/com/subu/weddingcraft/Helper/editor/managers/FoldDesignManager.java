package com.subu.weddingcraft.Helper.editor.managers;

import android.graphics.Bitmap;
import android.view.View;

import com.subu.weddingcraft.Helper.editor.EditorElement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Manages per-fold element collections and background bitmaps.
 * Single source of truth for "what is on each fold".
 */
public class FoldDesignManager {

    public static final String[] ALL_FOLDS = {"front", "left", "right", "back"};

    private final HashMap<String, List<EditorElement>> foldDesigns = new HashMap<>();
    private final HashMap<String, Bitmap> foldBackgrounds = new HashMap<>();

    /** Must be called during Activity creation before any fold operations. */
    public void initialize() {
        for (String fold : ALL_FOLDS) {
            foldDesigns.put(fold, new ArrayList<>());
            foldBackgrounds.put(fold, null);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Element management
    // ─────────────────────────────────────────────────────────────────────────

    public void addElement(String fold, EditorElement element) {
        List<EditorElement> list = foldDesigns.get(fold);
        if (list != null) list.add(element);
    }

    public void removeElement(String fold, EditorElement element) {
        List<EditorElement> list = foldDesigns.get(fold);
        if (list != null) list.remove(element);
    }

    /** Returns the live list (not a copy) – iterate defensively. */
    public List<EditorElement> getElements(String fold) {
        List<EditorElement> list = foldDesigns.get(fold);
        return list != null ? list : new ArrayList<>();
    }

    /**
     * Finds the EditorElement wrapper for a given View on the specified fold.
     * Returns null if not found.
     */
    public EditorElement findElement(String fold, View view) {
        for (EditorElement element : getElements(fold)) {
            if (element.view == view) return element;
        }
        return null;
    }

    /**
     * Snapshots current position / property state for every element on the fold.
     * Call this before switching away from a fold.
     */
    public void snapshotFold(String fold) {
        for (EditorElement element : getElements(fold)) {
            element.updatePosition();
            element.updateProperties();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Background management
    // ─────────────────────────────────────────────────────────────────────────

    public void setBackground(String fold, Bitmap bitmap) {
        foldBackgrounds.put(fold, bitmap);
    }

    /** Returns null if no background has been set for this fold. */
    public Bitmap getBackground(String fold) {
        return foldBackgrounds.get(fold);
    }

    /**
     * Returns true if at least one fold has a non-null background.
     * Used to gate element-addition before any background is chosen.
     */
    public boolean hasAnyBackground() {
        for (Bitmap bg : foldBackgrounds.values()) {
            if (bg != null) return false;
        }
        return true;
    }

    public boolean hasFoldBackground(String fold) {
        return foldBackgrounds.get(fold) != null;
    }
}