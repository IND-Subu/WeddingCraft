//package com.subu.weddingcraft;
//
//import android.annotation.SuppressLint;
//import android.content.ContentResolver;
//import android.content.ContentValues;
//import android.content.Intent;
//import android.graphics.Bitmap;
//import android.graphics.BitmapFactory;
//import android.graphics.Color;
//import android.graphics.Paint;
//import android.graphics.Typeface;
//import android.graphics.pdf.PdfDocument;
//import android.net.Uri;
//import android.os.Bundle;
//import android.os.Environment;
//import android.os.Handler;
//import android.provider.MediaStore;
//import android.util.Log;
//import android.util.TypedValue;
//import android.view.Gravity;
//import android.view.MotionEvent;
//import android.view.View;
//import android.view.ViewGroup;
//import android.widget.Button;
//import android.widget.EditText;
//import android.widget.FrameLayout;
//import android.widget.GridLayout;
//import android.widget.ImageView;
//import android.widget.LinearLayout;
//import android.widget.ScrollView;
//import android.widget.SeekBar;
//import android.widget.TextView;
//import android.widget.Toast;
//
//import androidx.activity.result.ActivityResultLauncher;
//import androidx.activity.result.contract.ActivityResultContracts;
//import androidx.appcompat.app.AlertDialog;
//import androidx.core.content.res.ResourcesCompat;
//
//import com.subu.weddingcraft.Helper.editor.BackgroundRemovalHelper;
//import com.subu.weddingcraft.Helper.editor.BlendModeHelper;
//import com.subu.weddingcraft.Helper.editor.DraggableImageView;
//import com.subu.weddingcraft.Helper.editor.DraggableTextView;
//import com.subu.weddingcraft.Helper.editor.EditorElement;
//import com.subu.weddingcraft.Helper.editor.PhotoElementHelper;
//import com.subu.weddingcraft.cardviews.MyCards;
//
//import org.json.JSONArray;
//import org.json.JSONObject;
//
//import java.io.BufferedOutputStream;
//import java.io.ByteArrayOutputStream;
//import java.io.File;
//import java.io.FileInputStream;
//import java.io.FileOutputStream;
//import java.io.InputStream;
//import java.io.OutputStream;
//import java.nio.file.Files;
//import java.util.ArrayList;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Objects;
//import java.util.Stack;
//import java.util.function.Consumer;
//import java.util.zip.ZipEntry;
//import java.util.zip.ZipOutputStream;
//
///**
// * ═══════════════════════════════════════════════════════════════════════════
// * WedCardEditorActivity - Production-Ready Visual Wedding Card Editor
// * ═══════════════════════════════════════════════════════════════════════════
// * <p>
// * A professional-grade card editor with Canva-like functionality
// * Built for wedding invitation creation with advanced features
// * <p>
// * FEATURES:
// * ─────────
// * ✓ Multi-Fold Design (Front/Left/Right/Back)
// * ✓ Drag & Drop Elements (Text, Emoji, Photos)
// * ✓ Advanced Text Styling (Fonts, Colors, Sizes, Styles)
// * ✓ Photo Management (Upload, Background Removal, Blend Modes)
// * ✓ Universal Transparency Controls
// * ✓ Undo/Redo System (Per-Fold)
// * ✓ Export (PDF & .wedcard format)
// * ✓ Auto-Resize Text Views
// * ✓ Element Flipping & Rotation
// * ✓ Background Management
// * ✓ Selection & Multi-Tool Floating Toolbar
// * <p>
// * ARCHITECTURE:
// * ────────────
// * - Fold-based design preservation
// * - Action stack for undo/redo
// * - Helper classes for modularity
// * - Resource-based backgrounds
// *
// * @author Subrata Sahoo
// * @version 2.0 Production
// */
//public class CardEditorActivity extends BaseActivity {
//
//    private static final String TAG = "WedCardEditor";
//    private static final int TEXT_DEFAULT_SIZE = 26;
//    private static final int EMOJI_DEFAULT_SIZE = 48;
//    private static final float SHADOW_RADIUS = 4f;
//    private static final float SHADOW_DX = 2f;
//    private static final float SHADOW_DY = 2f;
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // INSTANCE VARIABLES
//    // ═══════════════════════════════════════════════════════════════════════
//    // Data Structures - Per-Fold Design
//    private final HashMap<String, Bitmap> foldBackgrounds = new HashMap<>();
//    private final HashMap<String, List<EditorElement>> foldDesigns = new HashMap<>();
//    private final HashMap<String, Stack<EditorAction>> undoStacks = new HashMap<>();
//    private final HashMap<String, Stack<EditorAction>> redoStacks = new HashMap<>();
//    // Core UI Components
//    private FrameLayout canvas;
//    private ImageView backgroundImage;
//    private LinearLayout topToolbar;
//    private LinearLayout floatingToolbar;
//    // State Management
//    private View selectedElement;
//    private String currentFold = "front";
//    private String theme;
//    private String eventType;
//    private boolean hasBackground = false;
//    // Helper Classes
//    private ActivityResultLauncher<Intent> imagePickerLauncher;
//    private BackgroundRemovalHelper bgRemovalHelper;
//    private PhotoElementHelper photoHelper;
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // LIFECYCLE METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    @SuppressLint("ClickableViewAccessibility")
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setBaseContentView(R.layout.activity_wedcard_editor);
//
//        // Initialize helpers
//        initializeHelpers();
//
//        // Get theme and event type
//        theme = getIntent().getStringExtra("theme");
//        eventType = getIntent().getStringExtra("type");
//        if (theme == null) theme = "royal";
//        if (eventType == null) eventType = "Marriage";
//
//        // Initialize image picker
//        setupImagePickerLauncher();
//
//        // Initialize fold designs
//        initializeFoldDesigns();
//
//        // Initialize views
//        initializeViews();
//
//        // Setup toolbars
//        setupTopToolbar();
//        setupBottomToolbar();
//        setupFloatingToolbar();
//
//        // Canvas click to deselect
//        canvas.setOnClickListener(v -> deselectAll());
//
//        // Check permissions
////        checkPermissions();
//
//        // Show welcome message if no background
//        showWelcomeMessageIfNeeded();
//    }
//
//    @Override
//    protected void onDestroy() {
//        super.onDestroy();
//        // Clean up resources
//        clearBitmaps();
//    }
//
//
//    private void initializeHelpers() {
//        bgRemovalHelper = new BackgroundRemovalHelper(this);
//        photoHelper = new PhotoElementHelper(this);
//    }
//
//    /**
//     * Initialize all view references
//     */
//    private void initializeViews() {
//        canvas = findViewById(R.id.editorCanvas);
//        backgroundImage = findViewById(R.id.backgroundImage);
//        topToolbar = findViewById(R.id.topToolbar);
//        floatingToolbar = findViewById(R.id.floatingToolbar);
//    }
//
//    /**
//     * Initialize fold designs for all 4 folds
//     * Each fold has independent design, undo/redo stacks, and background
//     */
//    private void initializeFoldDesigns() {
//        String[] folds = {"front", "left", "right", "back"};
//        for (String fold : folds) {
//            foldDesigns.put(fold, new ArrayList<>());
//            undoStacks.put(fold, new Stack<>());
//            redoStacks.put(fold, new Stack<>());
//            foldBackgrounds.put(fold, null);
//        }
//    }
//
//    /**
//     * Setup image picker launcher for photo uploads
//     */
//    private void setupImagePickerLauncher() {
//        imagePickerLauncher = registerForActivityResult(
//                new ActivityResultContracts.StartActivityForResult(),
//                result -> {
//                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
//                        Uri imageUri = result.getData().getData();
//                        if (imageUri != null) {
//                            addPhotoElement(imageUri, false);
//                        }
//                    }
//                }
//        );
//    }
//
//    /**
//     * Show welcome dialog if no background is set
//     */
//    private void showWelcomeMessageIfNeeded() {
//        new Handler().postDelayed(() -> {
//            if (!hasBackground) {
//                new AlertDialog.Builder(this)
//                        .setTitle("Welcome to Card Editor")
//                        .setMessage("Start by choosing a background for your card")
//                        .setPositiveButton("Choose Background", (d, w) -> showBackgroundPicker())
//                        .setCancelable(false)
//                        .show();
//            }
//        }, 500);
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // TOOLBAR SETUP METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Setup top toolbar with main actions
//     */
//    private void setupTopToolbar() {
//        findViewById(R.id.btnUndo).setOnClickListener(v -> undo());
//        findViewById(R.id.btnRedo).setOnClickListener(v -> redo());
//        findViewById(R.id.btnGenerate).setOnClickListener(v -> showGenerateOptions());
//        findViewById(R.id.btnClose).setOnClickListener(v -> onBackPressed());
//    }
//
//    /**
//     * Setup bottom toolbar with element addition tools
//     */
//    private void setupBottomToolbar() {
//        findViewById(R.id.btnAddText).setOnClickListener(v -> addTextElement());
//        findViewById(R.id.btnAddElement).setOnClickListener(v -> showElementPicker());
//        findViewById(R.id.btnAddPhoto).setOnClickListener(v -> openImagePicker());
//        findViewById(R.id.btnAddBackground).setOnClickListener(v -> showBackgroundPicker());
//        findViewById(R.id.btnChangeFold).setOnClickListener(v -> showFoldSelector());
//    }
//
//    /**
//     * Setup floating toolbar with editing tools
//     * Shows when an element is selected
//     */
//    private void setupFloatingToolbar() {
//        floatingToolbar.setVisibility(View.GONE);
//
//        // Basic actions
//        findViewById(R.id.btnDelete).setOnClickListener(v -> deleteSelected());
//        findViewById(R.id.btnEditText).setOnClickListener(v -> editSelectedText());
//        findViewById(R.id.btnDuplicateElement).setOnClickListener(v -> duplicateSelectedElement());
//        findViewById(R.id.btnBringFront).setOnClickListener(v -> bringToFront());
//
//        // Text formatting
//        findViewById(R.id.btnFont).setOnClickListener(v -> showFontPicker());
//        findViewById(R.id.btnColor).setOnClickListener(v -> showColorPicker());
//        findViewById(R.id.btnSize).setOnClickListener(v -> showSizePicker());
//
//        // Text alignment
//        findViewById(R.id.btnAlignLeft).setOnClickListener(v -> textAlign(Gravity.START));
//        findViewById(R.id.btnAlignCenter).setOnClickListener(v -> textAlign(Gravity.CENTER_HORIZONTAL));
//        findViewById(R.id.btnAlignRight).setOnClickListener(v -> textAlign(Gravity.END));
//
//        // Text styles
//        findViewById(R.id.btnTextBold).setOnClickListener(v -> textStyle(Typeface.BOLD));
//        findViewById(R.id.btnTextItalic).setOnClickListener(v -> textStyle(Typeface.ITALIC));
//        findViewById(R.id.btnTextNormal).setOnClickListener(v -> textStyle(Typeface.NORMAL));
//        findViewById(R.id.btnTextUnderlined).setOnClickListener(v -> toggleUnderline());
//
//        // Transform tools
//        findViewById(R.id.btnRotateView).setOnClickListener(v -> flipElement());
//        findViewById(R.id.btnBlend).setOnClickListener(v -> showBlendOptions());
//        findViewById(R.id.btnRemoveBg).setOnClickListener(v -> removeBackgroundFromSelected());
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // ELEMENT CREATION METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Add a text element to the canvas
//     * Features: Custom fonts, shadow, draggable, editable
//     */
//    private void addTextElement() {
//        if (validateBackgroundSet()) return;
//
//        DraggableTextView textView = createStyledTextView();
//        positionElementCenter(textView);
//        makeDraggable(textView);
//        makeTextViewResizable(textView);
//
//        // Double-tap to edit
//        textView.setOnClickListener(v -> {
//            if (System.currentTimeMillis() - textView.lastClickTime < 300) {
//                editText(textView);
//            }
//            textView.lastClickTime = System.currentTimeMillis();
//            selectElement(textView);
//        });
//
//        canvas.addView(textView);
//        registerElement(new EditorElement("text", textView));
//    }
//
//    /**
//     * Create styled text view with default properties
//     */
//    private DraggableTextView createStyledTextView() {
//        DraggableTextView textView = new DraggableTextView(this);
//        textView.setHint("Double tap to edit");
//        textView.setTextSize(TEXT_DEFAULT_SIZE);
//        textView.setTextColor(Color.WHITE);
//        textView.setShadowLayer(SHADOW_RADIUS, SHADOW_DX, SHADOW_DY, Color.BLACK);
//
//        try {
//            Typeface typeface = ResourcesCompat.getFont(this, R.font.cormorant_garamond_variable);
//            if (typeface != null) {
//                textView.setTypeface(typeface);
//            }
//        } catch (Exception e) {
//            Log.e(TAG, "Font not found, using default", e);
//        }
//
//        return textView;
//    }
//
//    /**
//     * Add emoji element to canvas
//     */
//    private void addEmojiElement(String emoji) {
//        if (validateBackgroundSet()) return;
//
//        String emojiChar = emoji.split(" ")[0];
//        DraggableTextView emojiView = new DraggableTextView(this);
//        emojiView.setText(emojiChar);
//        emojiView.setTextSize(EMOJI_DEFAULT_SIZE);
//
//        positionElementCenter(emojiView);
//        makeDraggable(emojiView);
//        makeTextViewResizable(emojiView);
//
//        emojiView.setOnClickListener(v -> selectElement(emojiView));
//
//        canvas.addView(emojiView);
//        registerElement(new EditorElement("emoji", emojiView));
//        selectElement(emojiView);
//    }
//
//    /**
//     * Add photo element from URI
//     * Supports blend modes and background removal
//     */
//    private void addPhotoElement(Uri imageUri, boolean isTransparent) {
//        if (validateBackgroundSet()) return;
//
//        DraggableImageView photoView = photoHelper.createPhotoView(
//                imageUri,
//                BlendModeHelper.BlendMode.NORMAL
//        );
//
//        if (photoView == null) return;
//
//        // Store URI for blend mode operations
//        photoView.setTag(R.id.tag_image_uri, imageUri);
//
//        FrameLayout.LayoutParams params = photoHelper.calculateInitialSize(
//                ((android.graphics.drawable.BitmapDrawable) photoView.getDrawable()).getBitmap()
//        );
//
//        // Position center
//        canvas.post(() -> {
//            int centerX = (canvas.getWidth() - params.width) / 2;
//            int centerY = (canvas.getHeight() - params.height) / 2;
//            params.leftMargin = Math.max(0, centerX);
//            params.topMargin = Math.max(0, centerY);
//            photoView.setLayoutParams(params);
//        });
//
//        makeDraggable(photoView);
//        photoHelper.makeResizable(photoView, canvas, this::selectElement);
//        photoView.setOnClickListener(v -> selectElement(photoView));
//
//        canvas.addView(photoView);
//        registerElement(new EditorElement("image", photoView));
//        selectElement(photoView);
//    }
//
//// Continued in Part 2...
//
//// ═══════════════════════════════════════════════════════════════════════
//    // ELEMENT MANIPULATION METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Make any view draggable with boundary constraints
//     * Includes tap detection for selection
//     */
//    @SuppressLint("ClickableViewAccessibility")
//    private void makeDraggable(View view) {
//        view.setOnTouchListener(new View.OnTouchListener() {
//            private float dX, dY;
//            private float startX, startY;
//
//            @Override
//            public boolean onTouch(View v, MotionEvent event) {
//                switch (event.getAction()) {
//                    case MotionEvent.ACTION_DOWN:
//                        dX = v.getX() - event.getRawX();
//                        dY = v.getY() - event.getRawY();
//                        startX = v.getX();
//                        startY = v.getY();
//                        selectElement(v);
//                        return true;
//
//                    case MotionEvent.ACTION_MOVE:
//                        float newX = event.getRawX() + dX;
//                        float newY = event.getRawY() + dY;
//
//                        // Boundary constraints
//                        if (canvas.getWidth() > 0 && canvas.getHeight() > 0 &&
//                                v.getWidth() > 0 && v.getHeight() > 0) {
//                            newX = Math.max(0, Math.min(newX, canvas.getWidth() - v.getWidth()));
//                            newY = Math.max(0, Math.min(newY, canvas.getHeight() - v.getHeight()));
//                            v.setX(newX);
//                            v.setY(newY);
//                        }
//                        return true;
//
//                    case MotionEvent.ACTION_UP:
//                        // Detect tap vs drag
//                        if (Math.abs(v.getX() - startX) < 10 && Math.abs(v.getY() - startY) < 10) {
//                            v.performClick();
//                        }
//                        return true;
//                }
//                return false;
//            }
//        });
//    }
//
//    /**
//     * Make TextView auto-resize to fit content
//     * Critical for text size/font changes
//     */
//    private void makeTextViewResizable(TextView textView) {
//        textView.post(() -> {
//            ViewGroup.LayoutParams lp = textView.getLayoutParams();
//            if (lp == null) {
//                lp = new FrameLayout.LayoutParams(
//                        ViewGroup.LayoutParams.WRAP_CONTENT,
//                        ViewGroup.LayoutParams.WRAP_CONTENT
//                );
//                textView.setLayoutParams(lp);
//            }
//
//            textView.measure(
//                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
//                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
//            );
//            textView.requestLayout();
//        });
//    }
//
//    private void positionElementCenter(View view) {
//        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
//                ViewGroup.LayoutParams.WRAP_CONTENT,
//                ViewGroup.LayoutParams.WRAP_CONTENT
//        );
//
//        canvas.post(() -> {
//            int centerX = canvas.getWidth() / 2 - 100;
//            int centerY = canvas.getHeight() / 2 - 50;
//            params.leftMargin = Math.max(0, centerX);
//            params.topMargin = Math.max(0, centerY);
//            view.setLayoutParams(params);
//        });
//    } // Useless
//
//    /**
//     * Register element in current fold design
//     * Adds to undo stack
//     */
//    private void registerElement(EditorElement element) {
//        Objects.requireNonNull(foldDesigns.get(currentFold)).add(element);
//        pushUndoAction(new AddElementAction(element, currentFold));
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // SELECTION & TOOLBAR POSITIONING
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Select element and show floating toolbar
//     * Positions toolbar intelligently above/below element
//     */
//    private void selectElement(View element) {
//        deselectAll();
//        selectedElement = element;
//
//        element.setBackgroundResource(R.drawable.selection_border);
//        floatingToolbar.setVisibility(View.VISIBLE);
//
//        // Smart toolbar positioning
//        positionFloatingToolbar(element);
//    }
//
//    /**
//     * Position floating toolbar relative to selected element
//     * Places above element, or below if insufficient space
//     */
//    private void positionFloatingToolbar(View element) {
//        ViewGroup.LayoutParams layoutParams = floatingToolbar.getLayoutParams();
//
//        if (layoutParams instanceof androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) {
//            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams params =
//                    (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) layoutParams;
//
//            // Calculate Y position - place above element with offset
//            int toolbarY = (int) (element.getY() + canvas.getY() - floatingToolbar.getHeight() - 200);
//
//            // If toolbar goes off top, place below element
//            if (toolbarY < topToolbar.getHeight() + 20) {
//                toolbarY = (int) (element.getY() + canvas.getY() + element.getHeight() + 20);
//            }
//
//            params.topMargin = toolbarY;
//            floatingToolbar.setLayoutParams(params);
//        }
//    }
//
//    /**
//     * Deselect all elements and hide toolbar
//     */
//    private void deselectAll() {
//        if (selectedElement != null) {
//            selectedElement.setBackground(null);
//            selectedElement = null;
//        }
//        floatingToolbar.setVisibility(View.GONE);
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // TEXT EDITING METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Edit selected text element
//     */
//    private void editSelectedText() {
//        if (selectedElement instanceof TextView) {
//            editText((TextView) selectedElement);
//        }
//    }
//
//    /**
//     * Show text edit dialog
//     */
//    private void editText(TextView textView) {
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Edit Text");
//
//        final EditText input = new EditText(this);
//        input.setText(textView.getText());
//        input.setSelection(input.getText().length());
//        builder.setView(input);
//
//        builder.setPositiveButton("OK", (dialog, which) -> {
//            textView.setText(input.getText().toString());
//            makeTextViewResizable(textView); // Auto-resize after edit
//        });
//        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
//
//        builder.show();
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // TEXT FORMATTING METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Show font picker with preview
//     */
//    private void showFontPicker() {
//        if (!(selectedElement instanceof TextView)) return;
//
//        String[] fonts = {
//                "Great Vibes (Script)",
//                "Cormorant Garamond (Serif)",
//                "Poppins (Sans-serif)",
//                "Cinzel Decorative (Ornate)",
//                "Noto Serif Devanagari (Hindi)"
//        };
//
//        int[] fontResources = {
//                R.font.great_vibes_regular,
//                R.font.cormorant_garamond_variable,
//                R.font.poppins_regular,
//                R.font.cinzel_decorative_regular,
//                R.font.noto_serif_variable
//        };
//
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Choose Font");
//
//        builder.setItems(fonts, (dialog, which) -> {
//            TextView tv = (TextView) selectedElement;
//
//            // Preserve current style (bold/italic)
//            int currentStyle = Typeface.NORMAL;
//            if (tv.getTypeface() != null) {
//                currentStyle = tv.getTypeface().getStyle();
//            }
//
//            Typeface baseTypeface = ResourcesCompat.getFont(this, fontResources[which]);
//
//            if (baseTypeface != null) {
//                if (currentStyle != Typeface.NORMAL) {
//                    Typeface styledTypeface = Typeface.create(baseTypeface, currentStyle);
//                    tv.setTypeface(styledTypeface);
//                } else {
//                    tv.setTypeface(baseTypeface);
//                }
//
//                makeTextViewResizable(tv);
//            }
//        });
//
//        builder.show();
//    }
//
//    /**
//     * Show color picker
//     */
//    private void showColorPicker() {
//        if (!(selectedElement instanceof TextView)) return;
//
//        String[] colors = {
//                "White", "Cream", "Gold", "Black", "Red",
//                "Pink", "Purple", "Blue", "Green", "Orange"
//        };
//
//        int[] colorValues = {
//                Color.WHITE,
//                Color.parseColor("#FFF8DC"),
//                Color.parseColor("#FFD700"),
//                Color.BLACK,
//                Color.RED,
//                Color.parseColor("#FFC0CB"),
//                Color.parseColor("#800080"),
//                Color.BLUE,
//                Color.GREEN,
//                Color.parseColor("#FF8C00")
//        };
//
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Choose Color");
//        builder.setItems(colors, (dialog, which) -> {
//            TextView tv = (TextView) selectedElement;
//            tv.setTextColor(colorValues[which]);
//        });
//        builder.show();
//    }
//
//    /**
//     * Show size picker with live preview
//     */
//    @SuppressLint("SetTextI18n")
//    private void showSizePicker() {
//        if (!(selectedElement instanceof TextView)) return;
//
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        View dialogView = getLayoutInflater().inflate(R.layout.dialog_size_picker, null);
//
//        SeekBar seekBar = dialogView.findViewById(R.id.sizeSeekBar);
//        TextView preview = dialogView.findViewById(R.id.sizePreview);
//
//        TextView tv = (TextView) selectedElement;
//        int currentSize = (int) (tv.getTextSize() / getResources().getDisplayMetrics().scaledDensity);
//        seekBar.setProgress(currentSize - 10);
//        preview.setText(currentSize + "sp");
//
//        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
//            @Override
//            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
//                int size = progress + 10;
//                preview.setText(size + "sp");
//                tv.setTextSize(size);
//
//                // Auto-resize container
//                makeTextViewResizable(tv);
//            }
//
//            @Override
//            public void onStartTrackingTouch(SeekBar seekBar) {
//            }
//
//            @Override
//            public void onStopTrackingTouch(SeekBar seekBar) {
//            }
//        });
//
//        builder.setView(dialogView);
//        builder.setPositiveButton("Done", null);
//        builder.show();
//    }
//
//    /**
//     * Apply text alignment
//     */
//    private void textAlign(int gravity) {
//        if (!(selectedElement instanceof TextView)) return;
//        ((TextView) selectedElement).setGravity(gravity);
//    }
//
//    /**
//     * Apply text style (bold/italic/normal)
//     * Preserves current font family
//     */
//    private void textStyle(int newStyle) {
//        if (!(selectedElement instanceof TextView)) return;
//
//        TextView tv = (TextView) selectedElement;
//        Typeface currentTypeface = tv.getTypeface();
//
//        if (currentTypeface == null) {
//            tv.setTypeface(null, newStyle);
//        } else {
//            // Merge style with current font
//            Typeface newTypeface = Typeface.create(currentTypeface, newStyle);
//            tv.setTypeface(newTypeface);
//        }
//
//        makeTextViewResizable(tv);
//    }
//
//    /**
//     * Toggle underline on text
//     */
//    private void toggleUnderline() {
//        if (!(selectedElement instanceof TextView)) return;
//
//        TextView tv = (TextView) selectedElement;
//        int flags = tv.getPaintFlags();
//
//        if ((flags & Paint.UNDERLINE_TEXT_FLAG) != 0) {
//            tv.setPaintFlags(flags & ~Paint.UNDERLINE_TEXT_FLAG);
//        } else {
//            tv.setPaintFlags(flags | Paint.UNDERLINE_TEXT_FLAG);
//        }
//
//        tv.invalidate();
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // ELEMENT TRANSFORM METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Flip selected element horizontally
//     * Works for all element types
//     */
//    private void flipElement() {
//        if (selectedElement == null) return;
//
//        float currentScaleX = selectedElement.getScaleX();
//        selectedElement.setScaleX(-currentScaleX);
//
//        Toast.makeText(this, "Element flipped", Toast.LENGTH_SHORT).show();
//    }
//
//    /**
//     * Bring selected element to front
//     */
//    private void bringToFront() {
//        if (selectedElement != null) {
//            selectedElement.bringToFront();
//            Toast.makeText(this, "Brought to front", Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    /**
//     * Duplicate selected element
//     * Creates exact copy with offset position
//     */
//    private void duplicateSelectedElement() {
//        if (selectedElement == null) return;
//
//        View original = selectedElement;
//        View duplicate = null;
//
//        // TEXT / EMOJI
//        if (original instanceof DraggableTextView) {
//            DraggableTextView src = (DraggableTextView) original;
//            DraggableTextView copy = new DraggableTextView(this);
//
//            copy.setText(src.getText());
//            copy.setTextSize(TypedValue.COMPLEX_UNIT_PX, src.getTextSize());
//            copy.setTextColor(src.getCurrentTextColor());
//            copy.setTypeface(src.getTypeface());
//            copy.setShadowLayer(SHADOW_RADIUS, SHADOW_DX, SHADOW_DY, Color.BLACK);
//
//            duplicate = copy;
//        }
//        // IMAGE
//        else if (original instanceof ImageView) {
//            ImageView src = (ImageView) original;
//            ImageView copy = new ImageView(this);
//
//            copy.setImageDrawable(src.getDrawable());
//            copy.setScaleType(src.getScaleType());
//
//            // Copy URI tag
//            Object uri = src.getTag(R.id.tag_image_uri);
//            if (uri != null) {
//                copy.setTag(R.id.tag_image_uri, uri);
//            }
//
//            duplicate = copy;
//        }
//
//        if (duplicate == null) return;
//
//        // Copy properties
//        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
//                original.getWidth(),
//                original.getHeight()
//        );
//        params.leftMargin = (int) original.getX() + 30;
//        params.topMargin = (int) original.getY() + 30;
//        duplicate.setLayoutParams(params);
//
//        duplicate.setRotation(original.getRotation());
//        duplicate.setScaleX(original.getScaleX());
//        duplicate.setScaleY(original.getScaleY());
//        duplicate.setAlpha(original.getAlpha());
//
//        // Make interactive
//        makeDraggable(duplicate);
//
//        if (duplicate instanceof TextView) {
//            makeTextViewResizable((TextView) duplicate);
//        }
//
//        duplicate.setOnClickListener(this::selectElement);
//
//        // Add to canvas
//        canvas.addView(duplicate);
//
//        // Register
//        EditorElement element = new EditorElement(
//                original instanceof ImageView ? "image" : "text",
//                duplicate
//        );
//        registerElement(element);
//        selectElement(duplicate);
//    }
//
//    /**
//     * Delete selected element
//     */
//    private void deleteSelected() {
//        if (selectedElement != null) {
//            List<EditorElement> elements = foldDesigns.get(currentFold);
//            EditorElement toDelete = null;
//
//            assert elements != null;
//            for (EditorElement element : elements) {
//                if (element.view == selectedElement) {
//                    toDelete = element;
//                    break;
//                }
//            }
//
//            if (toDelete != null) {
//                pushUndoAction(new DeleteElementAction(toDelete, currentFold));
//                elements.remove(toDelete);
//                canvas.removeView(selectedElement);
//                deselectAll();
//                Toast.makeText(this, "Element deleted", Toast.LENGTH_SHORT).show();
//            }
//        }
//    }
//
//// Continued in Part 3...
//
//// ═══════════════════════════════════════════════════════════════════════
//    // BLEND & TRANSPARENCY METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Show blend options for selected element
//     * Universal for all element types
//     */
//    private void showBlendOptions() {
//        if (selectedElement == null) {
//            Toast.makeText(this, "Select an element first", Toast.LENGTH_SHORT).show();
//            return;
//        }
//
//        showUniversalBlendDialog(selectedElement);
//    }
//
//    /**
//     * Universal blend dialog with presets + custom control
//     * Works for any View type
//     */
//    private void showUniversalBlendDialog(View view) {
//        String[] modes = {
//                "Normal (100%)",
//                "Fade (80%)",
//                "Light (60%)",
//                "Medium (40%)",
//                "Heavy (20%)"
//        };
//        float[] alphas = {1.0f, 0.8f, 0.6f, 0.4f, 0.2f};
//
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Element Transparency");
//
//        builder.setItems(modes, (d, which) -> {
//            view.setAlpha(alphas[which]);
//            Toast.makeText(this, modes[which] + " applied", Toast.LENGTH_SHORT).show();
//        });
//
//        builder.setNeutralButton("Custom", (d, w) -> showCustomAlphaDialog(view));
//        builder.show();
//    }
//
//    /**
//     * Custom alpha control with SeekBar
//     */
//    private void showCustomAlphaDialog(View view) {
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Custom Transparency");
//
//        LinearLayout layout = new LinearLayout(this);
//        layout.setOrientation(LinearLayout.VERTICAL);
//        layout.setPadding(50, 40, 50, 40);
//
//        TextView label = new TextView(this);
//        label.setText("Transparency: " + (int) (view.getAlpha() * 100) + "%");
//        label.setTextSize(16);
//        label.setGravity(Gravity.CENTER);
//
//        SeekBar seekBar = new SeekBar(this);
//        seekBar.setMax(100);
//        seekBar.setProgress((int) (view.getAlpha() * 100));
//        seekBar.setPadding(0, 20, 0, 20);
//
//        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
//            @Override
//            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
//                float alpha = progress / 100f;
//                view.setAlpha(alpha);
//                label.setText("Transparency: " + progress + "%");
//            }
//
//            @Override
//            public void onStartTrackingTouch(SeekBar s) {
//            }
//
//            @Override
//            public void onStopTrackingTouch(SeekBar s) {
//            }
//        });
//
//        layout.addView(label);
//        layout.addView(seekBar);
//
//        builder.setView(layout);
//        builder.setPositiveButton("Done", null);
//        builder.show();
//    }
//
//    /**
//     * Remove background from selected image using ML Kit
//     */
//    private void removeBackgroundFromSelected() {
//        if (!(selectedElement instanceof ImageView)) {
//            Toast.makeText(this, "Select an image first", Toast.LENGTH_SHORT).show();
//            return;
//        }
//
//        Uri uri = (Uri) selectedElement.getTag(R.id.tag_image_uri);
//        if (uri == null) {
//            Toast.makeText(this, "Image source not available", Toast.LENGTH_SHORT).show();
//            return;
//        }
//
//        removeImageBackground(uri);
//    }
//
//    /**
//     * Process image background removal
//     */
//    private void removeImageBackground(Uri imageUri) {
//        final ImageView targetImageView = (ImageView) selectedElement;
//
//        bgRemovalHelper.setCallback(new BackgroundRemovalHelper.BackgroundRemovalCallback() {
//            @Override
//            public void onSuccess(Uri resultUri) {
//                runOnUiThread(() -> {
//                    try {
//                        InputStream inputStream = getContentResolver().openInputStream(resultUri);
//                        Bitmap newBitmap = BitmapFactory.decodeStream(inputStream);
//                        if (inputStream != null) inputStream.close();
//
//                        if (newBitmap != null) {
//                            targetImageView.setImageBitmap(newBitmap);
//                            targetImageView.setTag(R.id.tag_image_uri, resultUri);
//                            Toast.makeText(CardEditorActivity.this,
//                                    "Background removed!", Toast.LENGTH_SHORT).show();
//                        }
//                    } catch (Exception e) {
//                        Log.e(TAG, "Failed to load result", e);
//                        Toast.makeText(CardEditorActivity.this,
//                                "Failed to apply result", Toast.LENGTH_SHORT).show();
//                    }
//                });
//            }
//
//            @Override
//            public void onFailure(String error) {
//                runOnUiThread(() -> Toast.makeText(CardEditorActivity.this,
//                        "Background removal failed: " + error, Toast.LENGTH_SHORT).show());
//            }
//        });
//
//        bgRemovalHelper.removeBackgroundMLKit(imageUri);
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // UNDO/REDO SYSTEM
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Push action to undo stack
//     * Clears redo stack on new action
//     */
//    private void pushUndoAction(EditorAction action) {
//        Stack<EditorAction> undoStack = undoStacks.get(currentFold);
//        if (undoStack != null) {
//            undoStack.push(action);
//
//            // Clear redo stack
//            Stack<EditorAction> redoStack = redoStacks.get(currentFold);
//            if (redoStack != null) {
//                redoStack.clear();
//            }
//        }
//    }
//
//    /**
//     * Undo last action
//     */
//    private void undo() {
//        Stack<EditorAction> undoStack = undoStacks.get(currentFold);
//        if (undoStack != null && !undoStack.isEmpty()) {
//            EditorAction action = undoStack.pop();
//            action.undo();
//
//            Stack<EditorAction> redoStack = redoStacks.get(currentFold);
//            if (redoStack != null) {
//                redoStack.push(action);
//            }
//
//            deselectAll();
//            Toast.makeText(this, "Undo", Toast.LENGTH_SHORT).show();
//        } else {
//            Toast.makeText(this, "Nothing to undo", Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    /**
//     * Redo last undone action
//     */
//    private void redo() {
//        Stack<EditorAction> redoStack = redoStacks.get(currentFold);
//        if (redoStack != null && !redoStack.isEmpty()) {
//            EditorAction action = redoStack.pop();
//            action.redo();
//
//            Stack<EditorAction> undoStack = undoStacks.get(currentFold);
//            if (undoStack != null) {
//                undoStack.push(action);
//            }
//
//            deselectAll();
//            Toast.makeText(this, "Redo", Toast.LENGTH_SHORT).show();
//        } else {
//            Toast.makeText(this, "Nothing to redo", Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // BACKGROUND MANAGEMENT
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Show background picker with thumbnails
//     */
//    private void showBackgroundPicker() {
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Choose Background");
//
//        ScrollView scrollView = new ScrollView(this);
//        GridLayout gridLayout = new GridLayout(this);
//        gridLayout.setColumnCount(2);
//        gridLayout.setPadding(22, 22, 22, 22);
//
//        scrollView.addView(gridLayout);
//        builder.setView(scrollView);
//        builder.setNegativeButton("Close", null);
//
//        final AlertDialog dialog = builder.create();
//
//        try {
//            String folder = "backgrounds";
//            String[] files = getAssets().list(folder);
//
//            if (files == null || files.length == 0) {
//                Toast.makeText(this, "No backgrounds available", Toast.LENGTH_SHORT).show();
//                return;
//            }
//
//            int height = (int) TypedValue.applyDimension(
//                    TypedValue.COMPLEX_UNIT_DIP, 250,
//                    getResources().getDisplayMetrics()
//            );
//
//            int width = (int) TypedValue.applyDimension(
//                    TypedValue.COMPLEX_UNIT_DIP, 180,
//                    getResources().getDisplayMetrics()
//            );
//
//            for (String file : files) {
//                ImageView thumb = new ImageView(this);
//
//                GridLayout.LayoutParams params = new GridLayout.LayoutParams();
//                params.width = width;
//                params.height = height;
//                params.setMargins(12, 12, 12, 12);
//
//                thumb.setLayoutParams(params);
//                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
//                thumb.setBackgroundResource(R.drawable.selection_border);
//
//                InputStream in = getAssets().open(folder + "/" + file);
//                Bitmap bmp = BitmapFactory.decodeStream(in);
//                in.close();
//
//                thumb.setImageBitmap(bmp);
//
//                final Bitmap selectedBitmap = bmp;
//
//                thumb.setOnClickListener(v -> {
//                    foldBackgrounds.put(currentFold, selectedBitmap);
//                    backgroundImage.setImageBitmap(selectedBitmap);
//                    hasBackground = true;
//                    dialog.dismiss();
//                    Toast.makeText(this, "Background set", Toast.LENGTH_SHORT).show();
//                });
//
//                gridLayout.addView(thumb);
//            }
//
//            builder.setNeutralButton("Clear Background", (d, which) -> {
//                foldBackgrounds.put(currentFold, null);
//                backgroundImage.setImageDrawable(null);
//                backgroundImage.setBackgroundColor(Color.parseColor("#FFF7F0"));
//
//                hasBackground = false;
//                for (Bitmap bg : foldBackgrounds.values()) {
//                    if (bg != null) {
//                        hasBackground = true;
//                        break;
//                    }
//                }
//
//                Toast.makeText(this, "Background cleared for " + currentFold,
//                        Toast.LENGTH_SHORT).show();
//            });
//
//            dialog.show();
//
//        } catch (Exception e) {
//            Log.e(TAG, "Failed to load background images", e);
//            Toast.makeText(this, "Failed to load backgrounds", Toast.LENGTH_SHORT).show();
//        }
//    }
//
//    /**
//     * Restore background when switching folds
//     */
//    private void restoreBackground(String fold) {
//        Bitmap bg = foldBackgrounds.get(fold);
//
//        if (bg != null) {
//            backgroundImage.setImageBitmap(bg);
//        } else {
//            backgroundImage.setImageDrawable(null);
//            backgroundImage.setBackgroundColor(Color.parseColor("#FFF7F0"));
//        }
//    }
//
//    /**
//     * Validate background is set before adding elements
//     */
//    private boolean validateBackgroundSet() {
//        if (!hasBackground) {
//            new AlertDialog.Builder(this)
//                    .setTitle("No Background Set")
//                    .setMessage("Please set a background image before adding elements.")
//                    .setPositiveButton("Choose Background", (dialog, which) -> showBackgroundPicker())
//                    .setNegativeButton("Cancel", null)
//                    .show();
//            return true;
//        }
//        return false;
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // FOLD MANAGEMENT
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Show fold selector dialog
//     */
//    private void showFoldSelector() {
//        String[] folds = {"Front", "Left", "Right", "Back"};
//        String[] foldKeys = {"front", "left", "right", "back"};
//
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Switch to Fold");
//        builder.setItems(folds, (dialog, which) -> {
//            saveFoldDesign(currentFold);
//            currentFold = foldKeys[which];
//            loadFoldDesign(currentFold);
//            Toast.makeText(this, "Switched to " + folds[which], Toast.LENGTH_SHORT).show();
//        });
//        builder.show();
//    }
//
//    /**
//     * Save current fold design
//     * Updates element positions and properties
//     */
//    private void saveFoldDesign(String fold) {
//        List<EditorElement> elements = foldDesigns.get(fold);
//        if (elements != null) {
//            for (EditorElement element : elements) {
//                element.updatePosition();
//                element.updateProperties();
//            }
//        }
//    }
//
//    /**
//     * Load fold design
//     * Clears canvas and restores all elements
//     */
//    private void loadFoldDesign(String fold) {
//        // Clear canvas
//        canvas.removeAllViews();
//        canvas.addView(backgroundImage, 0);
//
//        // Restore background
//        restoreBackground(fold);
//
//        // Load elements
//        List<EditorElement> elements = foldDesigns.get(fold);
//        if (elements != null) {
//            for (EditorElement element : elements) {
//                canvas.addView(element.view);
//                makeDraggable(element.view);
//
//                if (element.view instanceof TextView) {
//                    makeTextViewResizable((TextView) element.view);
//                }
//
//                element.view.setOnClickListener(v -> {
//                    if (element.view instanceof DraggableTextView) {
//                        DraggableTextView dtv = (DraggableTextView) element.view;
//                        if (System.currentTimeMillis() - dtv.lastClickTime < 300) {
//                            editText(dtv);
//                        }
//                        dtv.lastClickTime = System.currentTimeMillis();
//                    }
//                    selectElement(element.view);
//                });
//            }
//        }
//        deselectAll();
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // ELEMENT PICKER DIALOGS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Show emoji/element picker
//     */
//    private void showElementPicker() {
//        String[] elements = {
//                "🕉️ Om Symbol", "🙏 Namaste Hands", "💐 Flower", "✨ Sparkles",
//                "💍 Wedding Rings", "🎂 Cake", "🎉 Party Popper", "❤️ Heart",
//                "🌸 Cherry Blossom", "🎊 Confetti", "🔔 Bell", "🦚 Peacock"
//        };
//
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Add Element");
//        builder.setItems(elements, (dialog, which) -> addEmojiElement(elements[which]));
//        builder.show();
//    }
//
//    /**
//     * Open system image picker
//     */
//    private void openImagePicker() {
//        Intent intent = new Intent(Intent.CATEGORY_APP_GALLERY);
//        intent.setType("image/*");
//        imagePickerLauncher.launch(intent);
//    }
//
//// Continued in Part 4...
//
//// ═══════════════════════════════════════════════════════════════════════
//    // EXPORT & GENERATION METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Show export options dialog
//     */
//    private void showGenerateOptions() {
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Export Card");
//
//        View view = getLayoutInflater().inflate(R.layout.dialog_export_options, null);
//
//        Button btnPdf = view.findViewById(R.id.btnExportPdf);
//        Button btnWedCard = view.findViewById(R.id.btnExportWedcard);
//
//        builder.setView(view);
//        AlertDialog dialog = builder.create();
//
//        btnPdf.setOnClickListener(v -> {
//            dialog.dismiss();
//            showEnterFileNameDialog(fileName ->
//                    new Thread(() -> exportAsPdf(fileName)).start()
//            );
//        });
//
//        btnWedCard.setOnClickListener(v -> {
//            dialog.dismiss();
//            showEnterFileNameDialog(filename ->
//                    new Thread(() -> captureAndSaveAllFolds(filename)).start()
//            );
//        });
//
//        dialog.show();
//    }
//
//    /**
//     * Show filename input dialog
//     */
//    private void showEnterFileNameDialog(Consumer<String> callback) {
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Enter File Name");
//
//        EditText editTextName = new EditText(this);
//        editTextName.setHint("Couple / Event name");
//        editTextName.setPadding(50, 30, 50, 30);
//
//        builder.setView(editTextName);
//
//        builder.setPositiveButton("OK", (dialog, which) -> {
//            String filename = editTextName.getText().toString().trim();
//            if (filename.isEmpty()) {
//                Toast.makeText(this, "Please enter a name", Toast.LENGTH_SHORT).show();
//                return;
//            }
//            // Sanitize filename
//            filename = filename.replaceAll("[^a-zA-Z0-9_' ]", "").replace(" ", "_");
//            callback.accept(filename);
//        });
//
//        builder.setNegativeButton("Cancel", null);
//        builder.show();
//    }
//
//    /**
//     * Export all folds as PDF
//     */
//    private void exportAsPdf(String filename) {
//        try {
//            HashMap<String, Bitmap> foldBitmaps = new HashMap<>();
//            String[] folds = {"front", "left", "right", "back"};
//
//            // Save current fold
//            runOnUiThread(() -> saveFoldDesign(currentFold));
//            Thread.sleep(100);
//
//            // Capture all folds
//            for (String fold : folds) {
//                runOnUiThread(() -> loadFoldDesign(fold));
//                Thread.sleep(300); // Wait for UI update
//
//                Bitmap bmp = captureFold();
//                if (bmp != null) {
//                    foldBitmaps.put(fold, bmp);
//                }
//            }
//
//            // Restore current fold
//            runOnUiThread(() -> loadFoldDesign(currentFold));
//
//            // Create PDF
//            createPdfFromBitmaps(foldBitmaps, filename);
//
//        } catch (Exception e) {
//            Log.e(TAG, "PDF export failed", e);
//            runOnUiThread(() ->
//                    Toast.makeText(this, "PDF export failed", Toast.LENGTH_SHORT).show()
//            );
//        }
//    }
//
//    /**
//     * Create PDF document from fold bitmaps
//     */
//    private void createPdfFromBitmaps(HashMap<String, Bitmap> foldBitmaps, String filename)
//            throws Exception {
//
//        PdfDocument document = new PdfDocument();
//        String[] order = {"front", "left", "right", "back"};
//
//        for (int i = 0; i < order.length; i++) {
//            Bitmap bmp = foldBitmaps.get(order[i]);
//            if (bmp == null) continue;
//
//            PdfDocument.PageInfo pageInfo =
//                    new PdfDocument.PageInfo.Builder(bmp.getWidth(), bmp.getHeight(), i + 1).create();
//
//            PdfDocument.Page page = document.startPage(pageInfo);
//            page.getCanvas().drawBitmap(bmp, 0, 0, null);
//            document.finishPage(page);
//        }
//
//        // Save to cache first
//        File pdfFile = new File(getCacheDir(), filename + ".pdf");
//        FileOutputStream fos = new FileOutputStream(pdfFile);
//        document.writeTo(fos);
//        document.close();
//        fos.close();
//
//        // Move to Downloads
//        savePdfToDownloads(pdfFile, filename);
//    }
//
//    /**
//     * Save PDF to Downloads folder
//     */
//    private void savePdfToDownloads(File temp, String name) throws Exception {
//        File outDir = new File(
//                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
//                "WeddingCraft"
//        );
//
//        if (!outDir.exists()) {
//            outDir.mkdirs();
//        }
//
//        File outFile = new File(outDir, name + ".pdf");
//
//        try (FileInputStream in = new FileInputStream(temp);
//             FileOutputStream out = new FileOutputStream(outFile)) {
//
//            byte[] buffer = new byte[4096];
//            int len;
//            while ((len = in.read(buffer)) > 0) {
//                out.write(buffer, 0, len);
//            }
//
//            runOnUiThread(() -> {
//                Toast.makeText(this,
//                        "PDF saved to Downloads/WeddingCraft/",
//                        Toast.LENGTH_LONG).show();
//                finish();
//            });
//
//        } catch (Exception e) {
//            Log.e(TAG, "Failed to save PDF", e);
//            runOnUiThread(() ->
//                    Toast.makeText(this, "Failed to save PDF", Toast.LENGTH_SHORT).show()
//            );
//        }
//    }
//
//    /**
//     * Capture and save all folds as .wedcard file
//     */
//    private void captureAndSaveAllFolds(String filename) {
//        try {
//            HashMap<String, Bitmap> foldBitmaps = new HashMap<>();
//            String[] folds = {"front", "left", "right", "back"};
//
//            // Save current fold
//            runOnUiThread(() -> saveFoldDesign(currentFold));
//            Thread.sleep(100);
//
//            // Capture all folds
//            for (String fold : folds) {
//                runOnUiThread(() -> loadFoldDesign(fold));
//                Thread.sleep(300);
//
//                Bitmap foldBitmap = captureFold();
//                if (foldBitmap != null) {
//                    foldBitmaps.put(fold, foldBitmap);
//                }
//            }
//
//            // Restore current fold
//            runOnUiThread(() -> loadFoldDesign(currentFold));
//
//            // Create wedcard file
//            createWedCardFile(foldBitmaps, filename);
//
//        } catch (Exception e) {
//            Log.e(TAG, "Error generating card", e);
//            runOnUiThread(() ->
//                    Toast.makeText(this, "Failed to generate card", Toast.LENGTH_SHORT).show()
//            );
//        }
//    }
//
//    /**
//     * Capture current fold as bitmap
//     */
//    private Bitmap captureFold() {
//        try {
//            canvas.setDrawingCacheEnabled(true);
//            canvas.buildDrawingCache();
//            Bitmap bitmap = Bitmap.createBitmap(canvas.getDrawingCache());
//            canvas.setDrawingCacheEnabled(false);
//            return bitmap;
//        } catch (Exception e) {
//            Log.e(TAG, "Failed to capture fold", e);
//            return null;
//        }
//    }
//
//    /**
//     * Create .wedcard file with all folds
//     */
//    private void createWedCardFile(HashMap<String, Bitmap> foldBitmaps, String filename) {
//        try {
//            File tempFile = new File(getCacheDir(), filename + ".wedcard");
//
//            try (ZipOutputStream zos = new ZipOutputStream(
//                    new BufferedOutputStream(Files.newOutputStream(tempFile.toPath())))) {
//
//                // Create card.json
//                JSONObject cardJson = new JSONObject();
//                cardJson.put("theme", theme);
//                cardJson.put("event_type", eventType != null ? eventType : "Custom");
//                cardJson.put("created", System.currentTimeMillis());
//
//                // Create folds array
//                JSONArray foldsArray = new JSONArray();
//                String[] foldNames = {"front", "left", "right", "back"};
//                String[] foldTypes = {"cover", "content", "content", "back"};
//
//                for (int i = 0; i < foldNames.length; i++) {
//                    JSONObject fold = new JSONObject();
//                    fold.put("fold", foldNames[i]);
//                    fold.put("type", foldTypes[i]);
//                    fold.put("image", "images/" + foldNames[i] + ".jpg");
//
//                    // Placeholder blocks
//                    JSONArray blocks = new JSONArray();
//                    JSONObject textBlock = new JSONObject();
//                    textBlock.put("type", "text");
//                    textBlock.put("content", "");
//                    blocks.put(textBlock);
//
//                    fold.put("blocks", blocks);
//                    foldsArray.put(fold);
//                }
//
//                cardJson.put("folds", foldsArray);
//
//                // Write card.json
//                ZipEntry jsonEntry = new ZipEntry("card.json");
//                zos.putNextEntry(jsonEntry);
//                zos.write(cardJson.toString(4).getBytes());
//                zos.closeEntry();
//
//                // Write fold images
//                for (String foldName : foldNames) {
//                    Bitmap bitmap = foldBitmaps.get(foldName);
//                    if (bitmap != null) {
//                        ZipEntry imgEntry = new ZipEntry("images/" + foldName + ".jpg");
//                        zos.putNextEntry(imgEntry);
//
//                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
//                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos);
//                        zos.write(baos.toByteArray());
//                        zos.closeEntry();
//                    }
//                }
//            }
//
//            // Save to storage
//            saveToStorage(tempFile, filename);
//
//        } catch (Exception e) {
//            Log.e(TAG, "Failed to create wedcard", e);
//            runOnUiThread(() ->
//                    Toast.makeText(this, "Failed to save card", Toast.LENGTH_SHORT).show()
//            );
//        }
//    }
//
//    /**
//     * Save .wedcard file to My Cards folder
//     */
//    private void saveToStorage(File tempFile, String fileName) {
//        try {
//
//            ContentResolver resolver = getContentResolver();
//
//            ContentValues values = new ContentValues();
//            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName + ".wedcard");
//            values.put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.imagemeter.image+zip");
//            values.put(MediaStore.MediaColumns.RELATIVE_PATH,
//                    Environment.DIRECTORY_DOCUMENTS + "/WeddingCraft/My Cards");
//            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
//
//            Uri uri = resolver.insert(
//                    MediaStore.Files.getContentUri("external"),
//                    values
//            );
//
//            if (uri == null) throw new Exception("Failed to create MediaStore record");
//
//            try (OutputStream out = resolver.openOutputStream(uri);
//                 FileInputStream in = new FileInputStream(tempFile)) {
//
//                byte[] buffer = new byte[4096];
//                int len;
//
//                while ((len = in.read(buffer)) > 0) {
//                    out.write(buffer, 0, len);
//                }
//            }
//
//            // Mark file as complete
//            values.clear();
//            values.put(MediaStore.MediaColumns.IS_PENDING, 0);
//            resolver.update(uri, values, null, null);
//
//            runOnUiThread(() -> {
//                Toast.makeText(this,
//                        "Card saved successfully!",
//                        Toast.LENGTH_SHORT).show();
//                showGoToMyCardsDialog();
//            });
//
//        } catch (Exception e) {
//            Log.e(TAG, "Failed to save card", e);
//            runOnUiThread(() ->
//                    Toast.makeText(this, "Failed to save card", Toast.LENGTH_SHORT).show()
//            );
//        }
//    }
//
//    /**
//     * Show dialog to navigate to My Cards
//     */
//    private void showGoToMyCardsDialog() {
//        AlertDialog.Builder builder = new AlertDialog.Builder(this);
//        builder.setTitle("Card Saved");
//        builder.setMessage("Your wedding card has been saved. View it in My Cards?");
//
//        builder.setPositiveButton("My Cards", (dialog, which) -> {
//            startActivity(new Intent(this, MyCards.class));
//            finish();
//        });
//
//        builder.setNegativeButton("Stay Here", (dialog, which) -> dialog.dismiss());
//        builder.show();
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // UTILITY METHODS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Clean up bitmap resources
//     */
//    private void clearBitmaps() {
//        for (Bitmap bitmap : foldBackgrounds.values()) {
//            if (bitmap != null && !bitmap.isRecycled()) {
//                bitmap.recycle();
//            }
//        }
//        foldBackgrounds.clear();
//    }
//
//    // ═══════════════════════════════════════════════════════════════════════
//    // INNER CLASSES - UNDO/REDO ACTIONS
//    // ═══════════════════════════════════════════════════════════════════════
//
//    /**
//     * Interface for undo/redo actions
//     */
//    interface EditorAction {
//        void undo();
//
//        void redo();
//    }
//
//    /**
//     * Add element action for undo/redo
//     */
//    class AddElementAction implements EditorAction {
//        private final EditorElement element;
//        private final String fold;
//
//        AddElementAction(EditorElement element, String fold) {
//            this.element = element;
//            this.fold = fold;
//        }
//
//        @Override
//        public void undo() {
//            Objects.requireNonNull(foldDesigns.get(fold)).remove(element);
//            if (element.view.getParent() != null) {
//                canvas.removeView(element.view);
//            }
//        }
//
//        @Override
//        public void redo() {
//            Objects.requireNonNull(foldDesigns.get(fold)).add(element);
//            canvas.addView(element.view);
//        }
//    }
//
//    /**
//     * Delete element action for undo/redo
//     */
//    class DeleteElementAction implements EditorAction {
//        private final EditorElement element;
//        private final String fold;
//
//        DeleteElementAction(EditorElement element, String fold) {
//            this.element = element;
//            this.fold = fold;
//        }
//
//        @Override
//        public void undo() {
//            Objects.requireNonNull(foldDesigns.get(fold)).add(element);
//            canvas.addView(element.view);
//        }
//
//        @Override
//        public void redo() {
//            Objects.requireNonNull(foldDesigns.get(fold)).remove(element);
//            canvas.removeView(element.view);
//        }
//    }
//}