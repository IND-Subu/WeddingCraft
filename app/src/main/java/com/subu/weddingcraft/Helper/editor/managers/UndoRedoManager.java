package com.subu.weddingcraft.Helper.editor.managers;

import com.subu.weddingcraft.Helper.editor.EditorElement;

import java.util.HashMap;
import java.util.Stack;

/**
 * Manages per-fold undo/redo stacks.
 * Keeps all undo/redo state decoupled from the Activity.
 */
public class UndoRedoManager {

    public interface EditorAction {
        void undo();
        void redo();
    }

    private final HashMap<String, Stack<EditorAction>> undoStacks = new HashMap<>();
    private final HashMap<String, Stack<EditorAction>> redoStacks = new HashMap<>();

    /** Call once per fold key during initialization. */
    public void registerFold(String fold) {
        undoStacks.put(fold, new Stack<>());
        redoStacks.put(fold, new Stack<>());
    }

    /**
     * Push a new action onto the undo stack for the given fold.
     * Clears the redo stack for that fold (standard undo/redo behaviour).
     */
    public void push(String fold, EditorAction action) {
        Stack<EditorAction> undo = undoStacks.get(fold);
        if (undo != null) {
            undo.push(action);
            Stack<EditorAction> redo = redoStacks.get(fold);
            if (redo != null) redo.clear();
        }
    }

    /**
     * Undo the last action for the given fold.
     * @return true if an action was undone, false if stack was empty.
     */
    public boolean undo(String fold) {
        Stack<EditorAction> undo = undoStacks.get(fold);
        if (undo != null && !undo.isEmpty()) {
            EditorAction action = undo.pop();
            action.undo();
            Stack<EditorAction> redo = redoStacks.get(fold);
            if (redo != null) redo.push(action);
            return true;
        }
        return false;
    }

    /**
     * Redo the last undone action for the given fold.
     * @return true if an action was redone, false if stack was empty.
     */
    public boolean redo(String fold) {
        Stack<EditorAction> redo = redoStacks.get(fold);
        if (redo != null && !redo.isEmpty()) {
            EditorAction action = redo.pop();
            action.redo();
            Stack<EditorAction> undo = undoStacks.get(fold);
            if (undo != null) undo.push(action);
            return true;
        }
        return false;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Built-in action implementations
    // ─────────────────────────────────────────────────────────────────────────

    /** Records adding an element so it can be removed on undo. */
    public static class AddElementAction implements EditorAction {

        private final EditorElement element;
        private final FoldDesignManager foldDesignManager;
        private final String fold;
        private final android.widget.FrameLayout canvas;

        public AddElementAction(EditorElement element,
                                FoldDesignManager foldDesignManager,
                                String fold,
                                android.widget.FrameLayout canvas) {
            this.element = element;
            this.foldDesignManager = foldDesignManager;
            this.fold = fold;
            this.canvas = canvas;
        }

        @Override
        public void undo() {
            foldDesignManager.removeElement(fold, element);
            if (element.view.getParent() != null) canvas.removeView(element.view);
        }

        @Override
        public void redo() {
            foldDesignManager.addElement(fold, element);
            canvas.addView(element.view);
        }
    }

    /** Records deleting an element so it can be restored on undo. */
    public static class DeleteElementAction implements EditorAction {

        private final EditorElement element;
        private final FoldDesignManager foldDesignManager;
        private final String fold;
        private final android.widget.FrameLayout canvas;

        public DeleteElementAction(EditorElement element,
                                   FoldDesignManager foldDesignManager,
                                   String fold,
                                   android.widget.FrameLayout canvas) {
            this.element = element;
            this.foldDesignManager = foldDesignManager;
            this.fold = fold;
            this.canvas = canvas;
        }

        @Override
        public void undo() {
            foldDesignManager.addElement(fold, element);
            canvas.addView(element.view);
        }

        @Override
        public void redo() {
            foldDesignManager.removeElement(fold, element);
            canvas.removeView(element.view);
        }
    }
}