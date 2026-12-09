package com.subu.weddingcraft.Helper.editor;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Log;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.InputStream;

public class PhotoElementHelper {
    private static final String TAG = "PhotoElementHelper";
    private final Context context;

    public PhotoElementHelper(Context context) {
        this.context = context;
    }

    // ============ CREATE PHOTO VIEW ============
    public DraggableImageView createPhotoView(Uri imageUri, BlendModeHelper.BlendMode blendMode) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(imageUri);
            Bitmap originalBitmap = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) inputStream.close();

            if (originalBitmap == null) {
                Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show();
                return null;
            }

            // Apply blend mode if not NORMAL
            Bitmap processedBitmap = originalBitmap;
            if (blendMode != BlendModeHelper.BlendMode.NORMAL) {
                int bgColor = android.graphics.Color.parseColor("#FFF7F0");
                processedBitmap = BlendModeHelper.applyBlendMode(originalBitmap, blendMode, bgColor);
            }

            DraggableImageView photoView = new DraggableImageView(context);
            photoView.setImageBitmap(processedBitmap);
            photoView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            photoView.setAdjustViewBounds(true);
            photoView.setTag(blendMode);

            return photoView;

        } catch (Exception e) {
            Log.e(TAG, "Error creating photo view", e);
            Toast.makeText(context, "Failed to add photo", Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    // ============ CALCULATE INITIAL SIZE ============
    public FrameLayout.LayoutParams calculateInitialSize(Bitmap bitmap) {
        int maxSize = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 300,
                context.getResources().getDisplayMetrics()
        );

        int width = Math.min(bitmap.getWidth(), maxSize);
        int height = Math.min(bitmap.getHeight(), maxSize);

        float aspectRatio = (float) bitmap.getWidth() / bitmap.getHeight();
        if (width > height) {
            height = (int) (width / aspectRatio);
        } else {
            width = (int) (height * aspectRatio);
        }

        return new FrameLayout.LayoutParams(width, height);
    }

    // ============ MAKE RESIZABLE (PINCH TO ZOOM) ============
    @SuppressLint("ClickableViewAccessibility")
    public void makeResizable(View view, FrameLayout canvas, OnElementSelectListener listener) {
        view.setOnTouchListener(new View.OnTouchListener() {
            private float initialDistance = 0f;
            private float initialScale = 1f;
            private float dX, dY;
            private float startX, startY;
            private int pointerCount = 0;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        pointerCount = 1;
                        dX = v.getX() - event.getRawX();
                        dY = v.getY() - event.getRawY();
                        startX = v.getX();
                        startY = v.getY();
                        if (listener != null) listener.onSelect(v);
                        return true;

                    case MotionEvent.ACTION_POINTER_DOWN:
                        pointerCount = event.getPointerCount();
                        if (pointerCount == 2) {
                            initialDistance = getDistance(event);
                            initialScale = v.getScaleX();
                        }
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        if (pointerCount == 2 && event.getPointerCount() == 2) {
                            float newDistance = getDistance(event);
                            if (initialDistance > 0) {
                                float scale = initialScale * (newDistance / initialDistance);
                                scale = Math.max(0.5f, Math.min(scale, 3.0f));
                                v.setScaleX(scale);
                                v.setScaleY(scale);
                            }
                        } else {
                            float newX = event.getRawX() + dX;
                            float newY = event.getRawY() + dY;

                            if (canvas.getWidth() > 0 && canvas.getHeight() > 0) {
                                newX = Math.max(0, Math.min(newX, canvas.getWidth() - v.getWidth()));
                                newY = Math.max(0, Math.min(newY, canvas.getHeight() - v.getHeight()));

                                v.setX(newX);
                                v.setY(newY);
                            }
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_POINTER_UP:
                        if (event.getPointerCount() == 1) {
                            pointerCount = 1;
                        } else {
                            pointerCount = 0;
                        }

                        if (Math.abs(v.getX() - startX) < 10 && Math.abs(v.getY() - startY) < 10) {
                            v.performClick();
                        }
                        return true;
                }
                return false;
            }

            private float getDistance(MotionEvent event) {
                if (event.getPointerCount() < 2) return 0;
                float x = event.getX(0) - event.getX(1);
                float y = event.getY(0) - event.getY(1);
                return (float) Math.sqrt(x * x + y * y);
            }
        });
    }

    public interface OnElementSelectListener {
        void onSelect(View element);
    }
}