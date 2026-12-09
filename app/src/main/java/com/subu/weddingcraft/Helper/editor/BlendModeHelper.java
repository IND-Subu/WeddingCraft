package com.subu.weddingcraft.Helper.editor;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.Log;

public class BlendModeHelper {
    private static final String TAG = "BlendModeHelper";

    public enum BlendMode {
        NORMAL,
        MULTIPLY,
        SCREEN,
        OVERLAY,
        SOFT_LIGHT,
        COLOR_BURN
    }

    // ============ APPLY BLEND MODE (PARALLEL) ============
    public static Bitmap applyBlendMode(Bitmap source, BlendMode mode, int bgColor) {
        if (mode == BlendMode.NORMAL) return source;

        int width = source.getWidth();
        int height = source.getHeight();

        Bitmap result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        int[] pixels = new int[width * height];
        source.getPixels(pixels, 0, width, 0, 0, width, height);

        int[] outputPixels = new int[width * height];

        int numThreads = Runtime.getRuntime().availableProcessors();
        Thread[] threads = new Thread[numThreads];
        int pixelsPerThread = pixels.length / numThreads;

        for (int t = 0; t < numThreads; t++) {
            final int start = t * pixelsPerThread;
            final int end = (t == numThreads - 1) ? pixels.length : (t + 1) * pixelsPerThread;

            threads[t] = new Thread(() -> {
                for (int i = start; i < end; i++) {
                    outputPixels[i] = blendPixel(pixels[i], bgColor, mode);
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

    // ============ BLEND INDIVIDUAL PIXELS ============
    private static int blendPixel(int src, int bg, BlendMode mode) {
        int srcR = Color.red(src);
        int srcG = Color.green(src);
        int srcB = Color.blue(src);
        int srcA = Color.alpha(src);

        int bgR = Color.red(bg);
        int bgG = Color.green(bg);
        int bgB = Color.blue(bg);

        int r, g, b;

        switch (mode) {
            case MULTIPLY:
                r = (srcR * bgR) / 255;
                g = (srcG * bgG) / 255;
                b = (srcB * bgB) / 255;
                break;

            case SCREEN:
                r = 255 - ((255 - srcR) * (255 - bgR)) / 255;
                g = 255 - ((255 - srcG) * (255 - bgG)) / 255;
                b = 255 - ((255 - srcB) * (255 - bgB)) / 255;
                break;

            case OVERLAY:
                r = blendOverlay(srcR, bgR);
                g = blendOverlay(srcG, bgG);
                b = blendOverlay(srcB, bgB);
                break;

            case SOFT_LIGHT:
                r = blendSoftLight(srcR, bgR);
                g = blendSoftLight(srcG, bgG);
                b = blendSoftLight(srcB, bgB);
                break;

            case COLOR_BURN:
                r = blendColorBurn(srcR, bgR);
                g = blendColorBurn(srcG, bgG);
                b = blendColorBurn(srcB, bgB);
                break;

            default:
                return src;
        }

        return Color.argb(srcA, r, g, b);
    }

    private static int blendOverlay(int src, int bg) {
        if (bg < 128) {
            return (2 * src * bg) / 255;
        } else {
            return 255 - (2 * (255 - src) * (255 - bg)) / 255;
        }
    }

    private static int blendSoftLight(int src, int bg) {
        float srcF = src / 255f;
        float bgF = bg / 255f;
        float result = (1 - 2 * bgF) * srcF * srcF + 2 * bgF * srcF;
        return (int) (result * 255);
    }

    private static int blendColorBurn(int src, int bg) {
        if (src == 0) return 0;
        return Math.max(0, 255 - ((255 - bg) * 255) / src);
    }
}