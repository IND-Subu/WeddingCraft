package com.subu.weddingcraft.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.subu.weddingcraft.R;

import java.util.List;

public class MediaStoreAdapter extends RecyclerView.Adapter<MediaStoreAdapter.ViewHolder> {
    private final List<String> filenames;

    public MediaStoreAdapter(List<String> filenames){
        this.filenames = filenames;
    }

    @NonNull
    @Override
    public MediaStoreAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TextView textView = new TextView(parent.getContext());
        textView.setPadding(24, 24, 24, 24);
        textView.setTextColor(Color.BLACK);
        textView.setTextSize(14);
        textView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        return new ViewHolder(textView);
    }

    @Override
    public void onBindViewHolder(@NonNull MediaStoreAdapter.ViewHolder holder, int position) {
        holder.textView.setText(filenames.get(position));
    }

    @Override
    public int getItemCount() {
        return filenames.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textView;

        public ViewHolder(@NonNull TextView itemView) {
            super(itemView);
            this.textView = itemView;
        }
    }
}