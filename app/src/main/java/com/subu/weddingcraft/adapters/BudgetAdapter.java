package com.subu.weddingcraft.adapters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.models.BudgetItem;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.ViewHolder> {
    private final Context context;
    private List<BudgetItem> items;
    private final OnItemClickListener clickListener;
    private final OnItemLongClickListener longClickListener;
    private final NumberFormat currencyFormat;

    public interface OnItemClickListener {
        void onItemClick(BudgetItem item);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(BudgetItem item);
    }

    public BudgetAdapter(Context context, List<BudgetItem> items,
                         OnItemClickListener clickListener,
                         OnItemLongClickListener longClickListener) {
        this.context = context;
        this.items = items;
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        this.currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_budget, parent, false);
        return new ViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BudgetItem item = items.get(position);

        holder.itemNameText.setText(item.getItemName());
        holder.categoryText.setText(item.getCategory() != null ? item.getCategory() : "General");

        // Calculate amounts
        double budget = item.getActualCost() > 0 ? item.getActualCost() : item.getEstimatedCost();
        double paid = item.getPaidAmount();
        double remaining = budget - paid;

        holder.budgetText.setText(currencyFormat.format(budget));
        holder.paidText.setText(currencyFormat.format(paid));
        holder.remainingText.setText(currencyFormat.format(remaining));

        // Progress bar
        int progress = budget > 0 ? (int) ((paid / budget) * 100) : 0;
        holder.paymentProgress.setProgress(progress);

        // Status badge
        String status = item.getStatus();
        holder.statusText.setText(status);

        int statusColor;
        switch (status) {
            case "Paid":
                statusColor = Color.parseColor("#4CAF50"); // Green
                break;
            case "Partial":
                statusColor = Color.parseColor("#FFC107"); // Orange
                break;
            default:
                statusColor = Color.parseColor("#F44336"); // Red
        }
        holder.statusText.setBackgroundColor(statusColor);

        // Vendor (if available)
        if (item.getVendor() != null && !item.getVendor().isEmpty()) {
            holder.vendorText.setVisibility(View.VISIBLE);
            holder.vendorText.setText("Vendor: " + item.getVendor());
        } else {
            holder.vendorText.setVisibility(View.GONE);
        }

        // Click listeners
        holder.itemView.setOnClickListener(v -> clickListener.onItemClick(item));
        holder.itemView.setOnLongClickListener(v -> {
            longClickListener.onItemLongClick(item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void updateList(List<BudgetItem> newItems) {
        this.items = newItems;
        notifyItemRangeChanged(0, newItems.size());
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView itemNameText, categoryText, statusText;
        TextView budgetText, paidText, remainingText, vendorText;
        LinearProgressIndicator paymentProgress;

        ViewHolder(View view) {
            super(view);
            itemNameText = view.findViewById(R.id.itemNameText);
            categoryText = view.findViewById(R.id.categoryText);
            statusText = view.findViewById(R.id.statusText);
            budgetText = view.findViewById(R.id.budgetText);
            paidText = view.findViewById(R.id.paidText);
            remainingText = view.findViewById(R.id.remainingText);
            vendorText = view.findViewById(R.id.vendorText);
            paymentProgress = view.findViewById(R.id.paymentProgress);
        }
    }
}