package com.subu.weddingcraft.Helper.editor;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.subu.weddingcraft.R;
import com.subu.weddingcraft.WedCard;

import java.util.HashMap;
import java.util.List;

public class ImageOnlyPagerAdapter extends RecyclerView.Adapter<ImageOnlyPagerAdapter.ImageViewHolder> {
    private final Context context;
    private final List<WedCard.Fold> folds;
    private final HashMap<String, Bitmap> imageMap;

    public ImageOnlyPagerAdapter(Context context, List<WedCard.Fold> folds, HashMap<String, Bitmap> imageMap) {
        this.context = context;
        this.folds = folds;
        this.imageMap = imageMap;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.fold_page_image_only, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        WedCard.Fold fold = folds.get(position);

        // Get the image for this fold
        Bitmap foldImage = imageMap.get(fold.image);

        if (foldImage != null) {
            holder.imageView.setImageBitmap(foldImage);
            holder.imageView.setScaleType(ImageView.ScaleType.FIT_XY);
        }
    }

    @Override
    public int getItemCount() {
        return folds != null ? folds.size() : 0; // ⚠️ THIS IS CRITICAL
    }

    public static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        public ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.fold_image_only);
        }
    }
}