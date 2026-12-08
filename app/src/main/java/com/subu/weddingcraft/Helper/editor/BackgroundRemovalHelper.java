package com.subu.weddingcraft.Helper.editor;

import android.app.ProgressDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter;
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;

public class BackgroundRemovalHelper {
    private static final String TAG = "BackgroundRemovalHelper";
    private final Context context;
    private ProgressDialog progressDialog;
    private BackgroundRemovalCallback callback;

    public interface BackgroundRemovalCallback {
        void onSuccess(Uri resultUri);
        void onFailure(String error);
    }

    public BackgroundRemovalHelper(Context context) {
        this.context = context;
    }

    public void setCallback(BackgroundRemovalCallback callback) {
        this.callback = callback;
    }

    // ============ ML KIT BACKGROUND REMOVAL ============
    public void removeBackgroundMLKit(Uri imageUri) {
        showProgress("Removing background...");

        new Thread(() -> {
            try {
                Bitmap originalBitmap = loadAndResizeBitmap(imageUri, 1024);

                if (originalBitmap == null) {
                    hideProgress();
                    showToast("Failed to load image");
                    if (callback != null) callback.onFailure("Failed to load image");
                    return;
                }

                InputImage image = InputImage.fromBitmap(originalBitmap, 0);

                SubjectSegmenterOptions options = new SubjectSegmenterOptions.Builder()
                        .enableForegroundBitmap()
                        .enableForegroundConfidenceMask()
                        .build();

                SubjectSegmenter segmenter = SubjectSegmentation.getClient(options);

                segmenter.process(image)
                        .addOnSuccessListener(result -> {
                            new Thread(() -> {
                                try {
                                    Bitmap foregroundBitmap = result.getForegroundBitmap();

                                    if (foregroundBitmap != null) {
                                        Bitmap refinedBitmap = refineEdges(
                                                foregroundBitmap,
                                                result.getForegroundConfidenceMask()
                                        );

                                        File tempFile = new File(context.getCacheDir(),
                                                "temp_nobg_" + System.currentTimeMillis() + ".png");
                                        FileOutputStream fos = new FileOutputStream(tempFile);
                                        refinedBitmap.compress(Bitmap.CompressFormat.PNG, 90, fos);
                                        fos.close();

                                        Uri transparentUri = Uri.fromFile(tempFile);

                                        hideProgress();
                                        showToast("Background removed!");
                                        if (callback != null) callback.onSuccess(transparentUri);

                                    } else {
                                        hideProgress();
                                        showToast("No subject detected");
                                        if (callback != null) callback.onFailure("No subject detected");
                                    }

                                } catch (Exception e) {
                                    Log.e(TAG, "Error processing result", e);
                                    hideProgress();
                                    if (callback != null) callback.onFailure(e.getMessage());
                                }

                                segmenter.close();
                            }).start();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "ML Kit segmentation failed", e);
                            hideProgress();
                            showToast("Using fallback method...");
                            removeBackgroundSimple(imageUri);
                        });

            } catch (Exception e) {
                Log.e(TAG, "Error in ML Kit background removal", e);
                hideProgress();
                if (callback != null) callback.onFailure(e.getMessage());
            }
        }).start();
    }

    // ============ SIMPLE BACKGROUND REMOVAL (FALLBACK) ============
    public void removeBackgroundSimple(Uri imageUri) {
        showProgress("Processing image...");

        new Thread(() -> {
            try {
                Bitmap originalBitmap = loadAndResizeBitmap(imageUri, 1024);

                if (originalBitmap == null) {
                    hideProgress();
                    showToast("Failed to load image");
                    if (callback != null) callback.onFailure("Failed to load image");
                    return;
                }

                Bitmap transparentBitmap = removeBackgroundParallel(originalBitmap);

                File tempFile = new File(context.getCacheDir(), "temp_simple_nobg.png");
                FileOutputStream fos = new FileOutputStream(tempFile);
                transparentBitmap.compress(Bitmap.CompressFormat.PNG, 90, fos);
                fos.close();

                Uri transparentUri = Uri.fromFile(tempFile);

                hideProgress();
                showToast("Background removed");
                if (callback != null) callback.onSuccess(transparentUri);

            } catch (Exception e) {
                Log.e(TAG, "Error in simple background removal", e);
                hideProgress();
                if (callback != null) callback.onFailure(e.getMessage());
            }
        }).start();
    }

    // ============ REFINE EDGES (MULTI-THREADED) ============
    private Bitmap refineEdges(Bitmap foreground, FloatBuffer confidenceMask) {
        if (confidenceMask == null) return foreground;

        int width = foreground.getWidth();
        int height = foreground.getHeight();

        Bitmap refined = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        int[] pixels = new int[width * height];
        foreground.getPixels(pixels, 0, width, 0, 0, width, height);

        int[] outputPixels = new int[width * height];

        confidenceMask.rewind();
        float[] confidenceArray = new float[width * height];
        confidenceMask.get(confidenceArray);

        int numThreads = Runtime.getRuntime().availableProcessors();
        Thread[] threads = new Thread[numThreads];
        int rowsPerThread = height / numThreads;

        for (int t = 0; t < numThreads; t++) {
            final int startRow = t * rowsPerThread;
            final int endRow = (t == numThreads - 1) ? height : (t + 1) * rowsPerThread;

            threads[t] = new Thread(() -> {
                for (int y = startRow; y < endRow; y++) {
                    for (int x = 0; x < width; x++) {
                        int index = y * width + x;
                        int pixel = pixels[index];

                        float confidence = confidenceArray[index] * 255f;

                        int alpha;
                        if (confidence < 30) {
                            alpha = 0;
                        } else if (confidence < 100) {
                            alpha = (int) ((confidence - 30) / 70f * 255f);
                        } else {
                            alpha = 255;
                        }

                        outputPixels[index] = Color.argb(
                                alpha,
                                Color.red(pixel),
                                Color.green(pixel),
                                Color.blue(pixel)
                        );
                    }
                }
            });

            threads[t].start();
        }

        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Log.e(TAG, "Thread interrupted", e);
            }
        }

        refined.setPixels(outputPixels, 0, width, 0, 0, width, height);
        return refined;
    }

    // ============ PARALLEL BACKGROUND REMOVAL ============
    private Bitmap removeBackgroundParallel(Bitmap source) {
        int width = source.getWidth();
        int height = source.getHeight();

        Bitmap result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        int edgeColor = detectBackgroundColorFast(source);
        int threshold = 40;

        int[] pixels = new int[width * height];
        source.getPixels(pixels, 0, width, 0, 0, width, height);

        int[] outputPixels = new int[width * height];

        int numThreads = Runtime.getRuntime().availableProcessors();
        Thread[] threads = new Thread[numThreads];
        int rowsPerThread = height / numThreads;

        for (int t = 0; t < numThreads; t++) {
            final int startRow = t * rowsPerThread;
            final int endRow = (t == numThreads - 1) ? height : (t + 1) * rowsPerThread;

            threads[t] = new Thread(() -> {
                for (int y = startRow; y < endRow; y++) {
                    for (int x = 0; x < width; x++) {
                        int index = y * width + x;
                        int pixel = pixels[index];

                        int colorDiff = Math.abs(Color.red(pixel) - Color.red(edgeColor)) +
                                Math.abs(Color.green(pixel) - Color.green(edgeColor)) +
                                Math.abs(Color.blue(pixel) - Color.blue(edgeColor));

                        if (colorDiff < threshold) {
                            outputPixels[index] = Color.TRANSPARENT;
                        } else {
                            outputPixels[index] = pixel;
                        }
                    }
                }
            });

            threads[t].start();
        }

        for (Thread thread : threads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                Log.e(TAG, "Thread interrupted", e);
            }
        }

        result.setPixels(outputPixels, 0, width, 0, 0, width, height);
        return result;
    }

    // ============ LOAD AND RESIZE BITMAP ============
    private Bitmap loadAndResizeBitmap(Uri uri, int maxSize) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(uri);

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeStream(input, null, options);
        if (input != null) input.close();

        int width = options.outWidth;
        int height = options.outHeight;
        int inSampleSize = 1;

        while (width > maxSize || height > maxSize) {
            width /= 2;
            height /= 2;
            inSampleSize *= 2;
        }

        input = context.getContentResolver().openInputStream(uri);
        options.inJustDecodeBounds = false;
        options.inSampleSize = inSampleSize;
        Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
        if (input != null) input.close();

        return bitmap;
    }

    // ============ DETECT BACKGROUND COLOR ============
    private int detectBackgroundColorFast(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        int[] samples = {
                bitmap.getPixel(0, 0),
                bitmap.getPixel(width - 1, 0),
                bitmap.getPixel(0, height - 1),
                bitmap.getPixel(width - 1, height - 1)
        };

        long r = 0, g = 0, b = 0;
        for (int pixel : samples) {
            r += Color.red(pixel);
            g += Color.green(pixel);
            b += Color.blue(pixel);
        }

        return Color.rgb((int)(r/4), (int)(g/4), (int)(b/4));
    }

    // ============ PROGRESS DIALOG ============
    private void showProgress(String message) {
        ((android.app.Activity) context).runOnUiThread(() -> {
            if (progressDialog == null) {
                progressDialog = new ProgressDialog(context);
                progressDialog.setCancelable(false);
            }
            progressDialog.setMessage(message);
            progressDialog.show();
        });
    }

    private void hideProgress() {
        ((android.app.Activity) context).runOnUiThread(() -> {
            if (progressDialog != null && progressDialog.isShowing()) {
                progressDialog.dismiss();
            }
        });
    }

    private void showToast(String message) {
        ((android.app.Activity) context).runOnUiThread(() ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        );
    }
}