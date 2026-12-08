package com.subu.weddingcraft;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.subu.weddingcraft.Helper.editor.BackgroundRemovalHelper;
import com.subu.weddingcraft.Helper.editor.BlendModeHelper;
import com.subu.weddingcraft.Helper.editor.DraggableImageView;
import com.subu.weddingcraft.Helper.editor.DraggableTextView;
import com.subu.weddingcraft.Helper.editor.EditorElement;
import com.subu.weddingcraft.Helper.editor.PhotoElementHelper;
import com.subu.weddingcraft.Helper.editor.managers.BackgroundPickerManager;
import com.subu.weddingcraft.Helper.editor.managers.BlendTransparencyManager;
import com.subu.weddingcraft.Helper.editor.managers.CanvasInteractionManager;
import com.subu.weddingcraft.Helper.editor.managers.ExportManager;
import com.subu.weddingcraft.Helper.editor.managers.FoldDesignManager;
import com.subu.weddingcraft.Helper.editor.managers.SelectionManager;
import com.subu.weddingcraft.Helper.editor.managers.TextStyleManager;
import com.subu.weddingcraft.Helper.editor.managers.UndoRedoManager;
import com.subu.weddingcraft.cardviews.MyCards;

import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;

/**
 * Visual Wedding Card Editor – refactored "thin coordinator" version.
 * <p>
 * All domain logic has been moved to dedicated Manager classes:
 * • FoldDesignManager      – per-fold element + background state
 * • UndoRedoManager        – per-fold undo / redo stacks
 * • SelectionManager       – selection highlight + floating-toolbar positioning
 * • TextStyleManager       – font / color / size / style dialogs
 * • BlendTransparencyManager – blend mode + transparency dialogs
 * • CanvasInteractionManager – drag, mirror, duplicate, bring-to-front
 * • BackgroundPickerManager  – asset-based background picker dialog
 * • ExportManager            – PDF + .EedCard export
 * <p>
 * The Activity is responsible only for:
 * – View initialization and toolbar wiring
 * – Fold switching (save snapshot → clear canvas → restore)
 * – Adding new text / emoji / photo elements to the canvas
 * – Delegating every action to the appropriate manager
 */
public class WedCardEditorActivity extends BaseActivity {
    private static final String TAG = "WedCardEditor";

    // ── Views ──────────────────────────────────────────────────────────────
    private FrameLayout canvas;
    private ImageView backgroundImage;
    private LinearLayout floatingToolbar;

    // ── State ──────────────────────────────────────────────────────────────
    private String currentFold = "front";

    // ── Managers ───────────────────────────────────────────────────────────
    private FoldDesignManager foldDesignManager;
    private UndoRedoManager undoRedoManager;
    private SelectionManager selectionManager;
    private TextStyleManager textStyleManager;
    private BlendTransparencyManager blendManager;
    private CanvasInteractionManager interactionManager;
    private BackgroundPickerManager backgroundPickerManager;
    private ExportManager exportManager;

    // ── Legacy helpers ─────────────────────────────────────────
    private BackgroundRemovalHelper bgRemovalHelper;
    private PhotoElementHelper photoHelper;

    // ── Image picker ───────────────────────────────────────────────────────
    private ActivityResultLauncher<Intent> imagePickerLauncher;


    // ══════════════════════════════════════════════════════════════════════
    // Lifecycle
    // ══════════════════════════════════════════════════════════════════════
    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_wedcard_editor);

        String eventType = getIntent().getStringExtra("type");
        if (eventType == null) eventType = "Marriage";

        // Initialize helpers
        bgRemovalHelper = new BackgroundRemovalHelper(this);
        photoHelper = new PhotoElementHelper(this);

        // Bind views
        canvas = findViewById(R.id.editorCanvas);
        backgroundImage = findViewById(R.id.backgroundImage);
        LinearLayout topToolbar = findViewById(R.id.topToolbar);
        floatingToolbar = findViewById(R.id.floatingToolbar);

        // Instantiate managers (order matters – some depend on others)
        foldDesignManager = new FoldDesignManager();
        foldDesignManager.initialize();

        undoRedoManager = new UndoRedoManager();
        for (String fold : FoldDesignManager.ALL_FOLDS) undoRedoManager.registerFold(fold);

        selectionManager = new SelectionManager(floatingToolbar, topToolbar, canvas);
        textStyleManager = new TextStyleManager(this);
        blendManager = new BlendTransparencyManager(this);
        backgroundPickerManager = new BackgroundPickerManager(this);
        exportManager = new ExportManager(this, eventType);

        interactionManager = new CanvasInteractionManager(
                this, canvas, foldDesignManager, undoRedoManager,
                element -> selectionManager.select(element));

        // Legacy helpers
        bgRemovalHelper = new BackgroundRemovalHelper(this);
        photoHelper = new PhotoElementHelper(this);

        setupImagePickerLauncher();
        setupTopToolbar();
        setupBottomToolbar();
        setupFloatingToolbar();

        canvas.setOnClickListener(v -> selectionManager.deselect());
        // Prompt user to set a background on first launch
        showBackgroundPicker();
    }

    // ══════════════════════════════════════════════════════════════════════
    // Toolbar setup
    // ══════════════════════════════════════════════════════════════════════
    private void setupTopToolbar() {
        findViewById(R.id.btnUndo).setOnClickListener(v -> handleUndo());
        findViewById(R.id.btnRedo).setOnClickListener(v -> handleRedo());
        findViewById(R.id.btnGenerate).setOnClickListener(v -> showGenerateOptions());
        findViewById(R.id.btnClose).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupBottomToolbar() {
        findViewById(R.id.btnAddText).setOnClickListener(v -> addTextElement());
        findViewById(R.id.btnAddElement).setOnClickListener(v -> showElementPicker());
        findViewById(R.id.btnAddPhoto).setOnClickListener(v -> openImagePicker());
        findViewById(R.id.btnAddBackground).setOnClickListener(v -> showBackgroundPicker());
        findViewById(R.id.btnChangeFold).setOnClickListener(v -> showFoldSelector());
    }

    private void setupFloatingToolbar() {
        floatingToolbar.setVisibility(View.GONE);

        findViewById(R.id.btnDelete).setOnClickListener(v -> deleteSelected());
        findViewById(R.id.btnEditText).setOnClickListener(v -> editSelectedText());

        findViewById(R.id.btnFont).setOnClickListener(v ->
                textStyleManager.showFontPicker(selectionManager.getSelected()));

        findViewById(R.id.btnColor).setOnClickListener(v ->
                textStyleManager.showColorPicker(selectionManager.getSelected()));

        findViewById(R.id.btnSize).setOnClickListener(v ->
                textStyleManager.showSizePicker(selectionManager.getSelected()));

        findViewById(R.id.btnBringFront).setOnClickListener(v ->
                interactionManager.bringToFront(selectionManager.getSelected()));

        findViewById(R.id.btnDuplicateElement).setOnClickListener(v ->
                interactionManager.duplicate(selectionManager.getSelected(), currentFold));

        findViewById(R.id.btnAlignLeft).setOnClickListener(v ->
                textStyleManager.alignLeft(selectionManager.getSelected()));

        findViewById(R.id.btnAlignRight).setOnClickListener(v ->
                textStyleManager.alignRight(selectionManager.getSelected()));

        findViewById(R.id.btnAlignCenter).setOnClickListener(v ->
                textStyleManager.alignCenter(selectionManager.getSelected()));

        findViewById(R.id.btnTextBold).setOnClickListener(v ->
                textStyleManager.applyStyle(selectionManager.getSelected(), Typeface.BOLD));

        findViewById(R.id.btnTextItalic).setOnClickListener(v ->
                textStyleManager.applyStyle(selectionManager.getSelected(), Typeface.ITALIC));

        findViewById(R.id.btnTextUnderlined).setOnClickListener(v ->
                textStyleManager.toggleUnderline(selectionManager.getSelected()));

        findViewById(R.id.btnTextNormal).setOnClickListener(v ->
                textStyleManager.applyStyle(selectionManager.getSelected(), Typeface.NORMAL));

        findViewById(R.id.btnRotateView).setOnClickListener(v ->
                interactionManager.mirrorHorizontally(selectionManager.getSelected()));

        findViewById(R.id.btnBlend).setOnClickListener(v -> {
            View sel = selectionManager.getSelected();
            if (sel == null) {
                Toast.makeText(this, "Select an element first", Toast.LENGTH_SHORT).show();
                return;
            }
            blendManager.showBlendAndTransparencyDialog(sel);
        });

        findViewById(R.id.btnRemoveBg).setOnClickListener(v -> {
            View sel = selectionManager.getSelected();
            if (sel instanceof ImageView) {
                Uri uri = (Uri) sel.getTag(R.id.tag_image_uri);
                if (uri != null) {
                    removeImageBackground(uri);
                } else {
                    Toast.makeText(this, "No URI found", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Select an image first", Toast.LENGTH_SHORT).show();
            }
        });
    }


    // ══════════════════════════════════════════════════════════════════════
    // Image picker
    // ══════════════════════════════════════════════════════════════════════
    private void setupImagePickerLauncher() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        if (imageUri != null) addPhotoElement(imageUri);
                    }
                });
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }


    // ══════════════════════════════════════════════════════════════════════
    // Add elements
    // ══════════════════════════════════════════════════════════════════════
    private void addPhotoElement(Uri imageUri) {
        if (validateBackgroundSet()) return;

        DraggableImageView photoView =
                photoHelper.createPhotoView(imageUri, BlendModeHelper.BlendMode.NORMAL);
        if (photoView == null) return;

        photoView.setTag(R.id.tag_image_uri, imageUri);

        FrameLayout.LayoutParams params = photoHelper.calculateInitialSize(
                ((android.graphics.drawable.BitmapDrawable) photoView.getDrawable()).getBitmap());

        canvas.post(() -> {
            int cx = (canvas.getWidth() - params.width) / 2;
            int cy = (canvas.getHeight() - params.height) / 2;
            params.leftMargin = Math.max(0, cx);
            params.topMargin = Math.max(0, cy);
            photoView.setLayoutParams(params);
        });

        interactionManager.makeDraggable(photoView);
        photoHelper.makeResizable(photoView, canvas, v -> selectionManager.select(v));
        photoView.setOnClickListener(v -> selectionManager.select(photoView));

        canvas.addView(photoView);

        EditorElement element = new EditorElement("image", photoView);
        foldDesignManager.addElement(currentFold, element);

        undoRedoManager.push(currentFold,
                new UndoRedoManager.AddElementAction(element, foldDesignManager, currentFold, canvas));

        selectionManager.select(photoView);
    }

    private void addTextElement() {
        if (validateBackgroundSet()) return;

        DraggableTextView textView = new DraggableTextView(this);
        textView.setHint("Double tap to edit");
        textView.setTextSize(26);
        textView.setTextColor(Color.WHITE);
        textView.setShadowLayer(4, 2, 2, Color.BLACK);

        try {
            Typeface typeface = ResourcesCompat.getFont(this, R.font.cormorant_garamond_variable);
            if (typeface != null) textView.setTypeface(typeface);
        } catch (Exception e) {
            Log.e(TAG, "Font not found, using default", e);
        }

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);

        canvas.post(() -> {
            params.leftMargin = Math.max(0, canvas.getWidth() / 2 - 100);
            params.topMargin = Math.max(0, canvas.getHeight() / 2 - 50);
            textView.setLayoutParams(params);
        });

        interactionManager.makeDraggable(textView);
        makeTextViewResizable(textView);

        textView.setOnClickListener(v -> {
            if (System.currentTimeMillis() - textView.lastClickTime < 300) {
                editText(textView);
            }
            textView.lastClickTime = System.currentTimeMillis();
            selectionManager.select(textView);
        });

        canvas.addView(textView);

        EditorElement element = new EditorElement("text", textView);
        foldDesignManager.addElement(currentFold, element);

        undoRedoManager.push(currentFold,
                new UndoRedoManager.AddElementAction(element, foldDesignManager, currentFold, canvas));
    }

    private void addEmojiElement(String emoji) {
        if (validateBackgroundSet()) return;

        String emojiChar = emoji.split(" ")[0];

        DraggableTextView emojiView = new DraggableTextView(this);
        emojiView.setText(emojiChar);
        emojiView.setTextSize(48);

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);

        canvas.post(() -> {
            params.leftMargin = Math.max(0, canvas.getWidth() / 2 - 50);
            params.topMargin = Math.max(0, canvas.getHeight() / 2 - 50);
            emojiView.setLayoutParams(params);
        });

        interactionManager.makeDraggable(emojiView);
        emojiView.setOnClickListener(v -> selectionManager.select(emojiView));

        canvas.addView(emojiView);

        EditorElement element = new EditorElement("emoji", emojiView);
        foldDesignManager.addElement(currentFold, element);

        undoRedoManager.push(currentFold,
                new UndoRedoManager.AddElementAction(element, foldDesignManager, currentFold, canvas));

        selectionManager.select(emojiView);
    }


    // ══════════════════════════════════════════════════════════════════════
    // Text editing
    // ══════════════════════════════════════════════════════════════════════
    private void editSelectedText() {
        View sel = selectionManager.getSelected();
        if (sel instanceof DraggableTextView) editText((DraggableTextView) sel);
    }

    private void editText(TextView textView) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Text");

        final EditText input = new EditText(this);
        input.setText(textView.getText());
        input.setSelection(input.getText().length());
        builder.setView(input);

        builder.setPositiveButton("OK", (d, w) -> textView.setText(input.getText().toString()));
        builder.setNegativeButton("Cancel", (d, w) -> d.cancel());
        builder.show();
    }


    // ══════════════════════════════════════════════════════════════════════
    // Background
    // ══════════════════════════════════════════════════════════════════════
    private void showBackgroundPicker() {
        backgroundPickerManager.showBackgroundPicker(
                backgroundImage.getAlpha(),
                new BackgroundPickerManager.BackgroundSelectedCallback() {
                    @Override
                    public void onBackgroundSelected(Bitmap bitmap) {
                        foldDesignManager.setBackground(currentFold, bitmap);
                        backgroundImage.setImageBitmap(bitmap);
                    }

                    @Override
                    public void onBackgroundCleared() {
                        foldDesignManager.setBackground(currentFold, null);
                        backgroundImage.setImageDrawable(null);
                        backgroundImage.setBackgroundColor(Color.parseColor("#FFF7F0"));
                        Toast.makeText(WedCardEditorActivity.this,
                                "Background cleared for " + currentFold, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void restoreBackground(String fold) {
        Bitmap bg = foldDesignManager.getBackground(fold);
        if (bg != null) {
            backgroundImage.setImageBitmap(bg);
        } else {
            backgroundImage.setImageDrawable(null);
            backgroundImage.setBackgroundColor(Color.parseColor("#FFF7F0"));
        }
    }


    // ══════════════════════════════════════════════════════════════════════
    // Background removal
    // ══════════════════════════════════════════════════════════════════════
    private void removeImageBackground(Uri imageUri) {
        final ImageView targetImageView = (ImageView) selectionManager.getSelected();

        bgRemovalHelper.setCallback(new BackgroundRemovalHelper.BackgroundRemovalCallback() {
            @Override
            public void onSuccess(Uri resultUri) {
                runOnUiThread(() -> {
                    try {
                        InputStream in = getContentResolver().openInputStream(resultUri);
                        Bitmap newBitmap = BitmapFactory.decodeStream(in);
                        if (in != null) in.close();

                        if (newBitmap != null) {
                            targetImageView.setImageBitmap(newBitmap);
                            targetImageView.setTag(R.id.tag_image_uri, resultUri);
                            Toast.makeText(WedCardEditorActivity.this,
                                    "Background removed!", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Failed to load bg-removal result", e);
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                runOnUiThread(() -> Toast.makeText(WedCardEditorActivity.this,
                        "Background removal failed", Toast.LENGTH_SHORT).show());
            }
        });

        bgRemovalHelper.removeBackgroundMLKit(imageUri);
    }


    // ══════════════════════════════════════════════════════════════════════
    // Fold management
    // ══════════════════════════════════════════════════════════════════════
    private void showFoldSelector() {
        String[] labels = {"Front", "Left", "Right", "Back"};
        String[] keys = {"front", "left", "right", "back"};

        new AlertDialog.Builder(this)
                .setTitle("Switch to Fold")
                .setItems(labels, (d, which) -> {
                    saveFoldDesign(currentFold);
                    currentFold = keys[which];
                    loadFoldDesign(currentFold);
                })
                .show();
    }

    private void saveFoldDesign(String fold) {
        foldDesignManager.snapshotFold(fold);
    }

    private void loadFoldDesign(String fold) {
        canvas.removeAllViews();
        canvas.addView(backgroundImage, 0);
        restoreBackground(fold);

        List<EditorElement> elements = foldDesignManager.getElements(fold);
        for (EditorElement element : elements) {
            canvas.addView(element.view);
            interactionManager.makeDraggable(element.view);

            element.view.setOnClickListener(v -> {
                if (element.view instanceof DraggableTextView) {
                    DraggableTextView dtv = (DraggableTextView) element.view;
                    if (System.currentTimeMillis() - dtv.lastClickTime < 300) editText(dtv);
                    dtv.lastClickTime = System.currentTimeMillis();
                }
                selectionManager.select(element.view);
            });
        }
        selectionManager.deselect();
    }

    // ══════════════════════════════════════════════════════════════════════
    // Delete / element picker
    // ══════════════════════════════════════════════════════════════════════
    private void deleteSelected() {
        View sel = selectionManager.getSelected();
        if (sel == null) return;

        EditorElement toDelete = foldDesignManager.findElement(currentFold, sel);
        if (toDelete == null) return;

        undoRedoManager.push(currentFold,
                new UndoRedoManager.DeleteElementAction(
                        toDelete, foldDesignManager, currentFold, canvas));

        foldDesignManager.removeElement(currentFold, toDelete);
        canvas.removeView(sel);
        selectionManager.deselect();
    }

    private void showElementPicker() {
        String[] elements = {
                "🕉️ Om Symbol", "🙏 Namaste Hands", "💐 Flower", "✨ Sparkles",
                "💍 Wedding Rings", "🎂 Cake", "🎉 Party Popper", "❤️ Heart"
        };

        new AlertDialog.Builder(this)
                .setTitle("Add Element")
                .setItems(elements, (d, which) -> addEmojiElement(elements[which]))
                .show();
    }

    // ══════════════════════════════════════════════════════════════════════
    // Undo / Redo
    // ══════════════════════════════════════════════════════════════════════
    private void handleUndo() {
        boolean did = undoRedoManager.undo(currentFold);
        if (did) {
            selectionManager.deselect();
            Toast.makeText(this, "Undo", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show();
        }
    }

    private void handleRedo() {
        boolean did = undoRedoManager.redo(currentFold);
        if (did) {
            selectionManager.deselect();
            Toast.makeText(this, "Redo", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show();
        }
    }


    // ══════════════════════════════════════════════════════════════════════
    // Export
    // ══════════════════════════════════════════════════════════════════════
    private void showGenerateOptions() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Generate Invitation PDF");

        View view = getLayoutInflater().inflate(R.layout.dialog_export_options, null);
        Button btnPdf = view.findViewById(R.id.btnExportPdf);
        
        // WeddingCraft now produces one hybrid PDF format only.
        btnPdf.setText("Generate WeddingCraft PDF");

        builder.setView(view);
        AlertDialog dialog = builder.create();

        btnPdf.setOnClickListener(v -> {
            dialog.dismiss();
            showEnterFileNameDialog((filename, date) ->
                    new Thread(() -> exportHybridPdf(filename, date)).start());
        });
        dialog.show();
    }

    private void exportHybridPdf(String filename, String date) {
        HashMap<String, Bitmap> bitmaps = captureFoldsSync();
        runOnUiThread(() -> loadFoldDesign(currentFold));

        exportManager.exportHybridPdf(bitmaps, filename, date, new ExportManager.ExportCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    Toast.makeText(WedCardEditorActivity.this,
                            "WeddingCraft PDF generated successfully", Toast.LENGTH_SHORT).show();
                    showGoToMyCards();
                });
            }

            @Override
            public void onFailure() {
                runOnUiThread(() ->
                        Toast.makeText(WedCardEditorActivity.this,
                                "PDF generation failed", Toast.LENGTH_LONG).show());
            }
        });
    }
//    private void exportAsWedCard(String filename, String date) {
//        HashMap<String, Bitmap> bitmaps = captureFoldsSync();
//        runOnUiThread(() -> loadFoldDesign(currentFold));
//
//        exportManager.exportAsWedCard(bitmaps, filename, date, new ExportManager.ExportCallback() {
//            @Override
//            public void onSuccess(String type) {
//                runOnUiThread(() -> {
//                    Toast.makeText(WedCardEditorActivity.this,
//                            "Invitation card generated successfully", Toast.LENGTH_SHORT).show();
//                    showGoToMyCards("wedcard");
//                });
//            }
//
//            @Override
//            public void onFailure() {
//                runOnUiThread(() ->
//                        Toast.makeText(WedCardEditorActivity.this,
//                                "Export failed", Toast.LENGTH_SHORT).show());
//            }
//        });
//    }


    /**
     * Iterates all folds, renders each on the UI thread, captures the canvas,
     * and returns a map of fold → Bitmap.  Must be called from a background thread.
     */
    private HashMap<String, Bitmap> captureFoldsSync() {
        HashMap<String, Bitmap> bitmaps = new HashMap<>();
        saveFoldDesign(currentFold);

        for (String fold : FoldDesignManager.ALL_FOLDS) {
            runOnUiThread(() -> loadFoldDesign(fold));
            try {
                Thread.sleep(300);
            } catch (InterruptedException ignored) {
            }

            Bitmap bmp = exportManager.captureFold(canvas);
            if (bmp != null) bitmaps.put(fold, bmp);
        }
        return bitmaps;
    }


    // ══════════════════════════════════════════════════════════════════════
    // File name / date dialog
    // ══════════════════════════════════════════════════════════════════════
    private void showEnterFileNameDialog(FileMetaCallback callback) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_event_metadata, null);

        TextInputLayout nameLayout = view.findViewById(R.id.inputLayoutName);
        TextInputEditText nameInput = view.findViewById(R.id.editTextName);
        TextInputLayout dateLayout = view.findViewById(R.id.inputLayoutDate);
        TextInputEditText dateInput = view.findViewById(R.id.editTextDate);

        builder.setView(view);
        builder.setTitle("Create Invitation");
        builder.setPositiveButton("Create", null);
        builder.setNegativeButton("Cancel", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        final String[] selectedDate = {null};

        dateInput.setOnClickListener(v -> {
            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText("Select Event Date")
                    .build();
            picker.show(getSupportFragmentManager(), "DATE_PICKER");
            picker.addOnPositiveButtonClickListener(selection -> {
                LocalDate date = Instant.ofEpochMilli(selection)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate();
                selectedDate[0] = date.toString();
                dateInput.setText(selectedDate[0]);
            });
        });

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String filename = nameInput.getText() != null
                    ? nameInput.getText().toString().trim() : "";

            if (filename.isEmpty()) {
                nameLayout.setError("Event name required");
                return;
            }
            nameLayout.setError(null);

            if (selectedDate[0] == null) {
                dateLayout.setError("Event date required");
                return;
            }
            dateLayout.setError(null);

            filename = filename.replaceAll("[^a-zA-Z0-9_' ]", "").replace(" ", "_");
            callback.onResult(filename, selectedDate[0]);
            dialog.dismiss();
        });
    }


    // ══════════════════════════════════════════════════════════════════════
    // Post-export navigation
    // ══════════════════════════════════════════════════════════════════════
    private void showGoToMyCards() {
        new AlertDialog.Builder(this)
                .setTitle("Go to MyCards")
                .setMessage("Your card is ready. Go to MyCards?")
                .setPositiveButton("MY CARDS", (d, w) -> {
                    startActivity(new Intent(this, MyCards.class));
                    finish();
                })
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .show();
    }


    // ══════════════════════════════════════════════════════════════════════
    // Guards & helpers
    // ══════════════════════════════════════════════════════════════════════

    /**
     * Returns true (and shows dialog) if no background has been set yet.
     */
    private boolean validateBackgroundSet() {
        if (foldDesignManager.hasAnyBackground()) {
            new AlertDialog.Builder(this)
                    .setTitle("No Background Set")
                    .setMessage("Please set a background image before adding elements.")
                    .setPositiveButton("Choose Background", (d, w) -> showBackgroundPicker())
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        }
        return false;
    }

    /**
     * Ensures the TextView auto-sizes its container after layout inflation.
     */
    private void makeTextViewResizable(TextView textView) {
        textView.post(() -> {
            ViewGroup.LayoutParams lp = textView.getLayoutParams();
            if (lp == null) {
                lp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                textView.setLayoutParams(lp);
            }
            textView.measure(
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            textView.requestLayout();
        });
    }


    // ══════════════════════════════════════════════════════════════════════
    // Callback interface
    // ══════════════════════════════════════════════════════════════════════
    public interface FileMetaCallback {
        void onResult(String filename, String eventDate);
    }
}