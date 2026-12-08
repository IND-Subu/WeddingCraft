package com.subu.weddingcraft.adapters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.subu.weddingcraft.R;
import com.subu.weddingcraft.models.Vendor;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class VendorAdapter extends RecyclerView.Adapter<VendorAdapter.ViewHolder> {
    private final Context context;
    private List<Vendor> vendors;
    private final OnItemClickListener clickListener;
    private final OnItemLongClickListener longClickListener;
    private final NumberFormat currencyFormat;

    public interface OnItemClickListener {
        void onItemClick(Vendor vendor);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Vendor vendor);
    }

    public VendorAdapter(Context context, List<Vendor> vendors,
                         OnItemClickListener clickListener,
                         OnItemLongClickListener longClickListener) {
        this.context = context;
        this.vendors = vendors;
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        this.currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_vendor, parent, false);
        return new ViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Vendor vendor = vendors.get(position);

        holder.nameText.setText(vendor.getName());
        holder.categoryText.setText(vendor.getCategory() != null ? vendor.getCategory() : "Service");
        holder.phoneText.setText(vendor.getPhone() != null ? vendor.getPhone() : "No phone");

        // Price
        double price = vendor.getFinalPrice() > 0 ? vendor.getFinalPrice() : vendor.getQuotedPrice();
        if (price > 0) {
            holder.priceText.setText(currencyFormat.format(price));
        } else {
            holder.priceText.setText("Price TBD");
        }

        // Status badge
        String status = vendor.getStatus();
        holder.statusText.setText(status);

        int statusColor;
        switch (status) {
            case "Confirmed":
                statusColor = Color.parseColor("#4CAF50"); // Green
                break;
            case "Booked":
                statusColor = Color.parseColor("#2196F3"); // Blue
                break;
            case "Cancelled":
                statusColor = Color.parseColor("#F44336"); // Red
                break;
            default:
                statusColor = Color.parseColor("#FFC107"); // Orange
        }
        holder.statusText.setBackgroundColor(statusColor);

        // Rating stars
        updateStars(holder, vendor.getRating());

        // Quick action buttons
        holder.callButton.setOnClickListener(v -> {
            if (vendor.getPhone() != null) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + vendor.getPhone()));
                context.startActivity(intent);
            }
        });

        holder.emailButton.setOnClickListener(v -> {
            if (vendor.getEmail() != null) {
                Intent intent = new Intent(Intent.ACTION_SENDTO);
                intent.setData(Uri.parse("mailto:" + vendor.getEmail()));
                context.startActivity(intent);
            }
        });

        // Click listeners
        holder.itemView.setOnClickListener(v -> clickListener.onItemClick(vendor));
        holder.itemView.setOnLongClickListener(v -> {
            longClickListener.onItemLongClick(vendor);
            return true;
        });
    }

    private void updateStars(ViewHolder holder, int rating) {
        ImageView[] stars = {holder.star1, holder.star2, holder.star3, holder.star4, holder.star5};

        for (int i = 0; i < 5; i++) {
            if (i < rating) {
                stars[i].setImageResource(R.drawable.ic_star_filled);
                stars[i].setColorFilter(Color.parseColor("#FFC107")); // Gold
            } else {
                stars[i].setImageResource(R.drawable.ic_star_outline);
                stars[i].setColorFilter(Color.parseColor("#CCCCCC")); // Gray
            }
        }
    }

    @Override
    public int getItemCount() {
        return vendors.size();
    }

    public void updateList(List<Vendor> newVendors) {
        this.vendors = newVendors;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nameText, categoryText, phoneText, priceText, statusText;
        ImageView star1, star2, star3, star4, star5;
        ImageButton callButton, emailButton;

        ViewHolder(View view) {
            super(view);
            nameText = view.findViewById(R.id.nameText);
            categoryText = view.findViewById(R.id.categoryText);
            phoneText = view.findViewById(R.id.phoneText);
            priceText = view.findViewById(R.id.priceText);
            statusText = view.findViewById(R.id.statusText);
            star1 = view.findViewById(R.id.star1);
            star2 = view.findViewById(R.id.star2);
            star3 = view.findViewById(R.id.star3);
            star4 = view.findViewById(R.id.star4);
            star5 = view.findViewById(R.id.star5);
            callButton = view.findViewById(R.id.callButton);
            emailButton = view.findViewById(R.id.emailButton);
        }
    }
}