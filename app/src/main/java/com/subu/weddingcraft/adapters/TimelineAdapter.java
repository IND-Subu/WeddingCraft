package com.subu.weddingcraft.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.subu.weddingcraft.R;
import com.subu.weddingcraft.models.TimelineEvent;

import java.util.List;

public class TimelineAdapter extends RecyclerView.Adapter<TimelineAdapter.ViewHolder> {
    private final Context context;
    private List<TimelineEvent> events;
    private final OnItemClickListener clickListener;
    private final OnItemLongClickListener longClickListener;

    public interface OnItemClickListener {
        void onItemClick(TimelineEvent event);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(TimelineEvent event);
    }

    public TimelineAdapter(Context context, List<TimelineEvent> events,
                           OnItemClickListener clickListener,
                           OnItemLongClickListener longClickListener) {
        this.context = context;
        this.events = events;
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_timeline_event, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TimelineEvent event = events.get(position);

        holder.titleText.setText(event.getTitle());
        holder.categoryText.setText(event.getCategory() != null ? event.getCategory() : "Event");
        holder.dateText.setText(event.getDate() != null ? event.getDate() : "No date");

        // Time (optional)
        if (event.getTime() != null && !event.getTime().isEmpty()) {
            holder.timeText.setVisibility(View.VISIBLE);
            holder.timeText.setText("• " + event.getTime());
        } else {
            holder.timeText.setVisibility(View.GONE);
        }

        // Location (optional)
        if (event.getLocation() != null && !event.getLocation().isEmpty()) {
            holder.locationLayout.setVisibility(View.VISIBLE);
            holder.locationText.setText(event.getLocation());
        } else {
            holder.locationLayout.setVisibility(View.GONE);
        }

        // Description (optional)
        if (event.getDescription() != null && !event.getDescription().isEmpty()) {
            holder.descriptionText.setVisibility(View.VISIBLE);
            holder.descriptionText.setText(event.getDescription());
        } else {
            holder.descriptionText.setVisibility(View.GONE);
        }

        // Completed status
        if (event.isCompleted()) {
            holder.completedIcon.setVisibility(View.VISIBLE);
            holder.titleText.setTextColor(Color.parseColor("#999999"));
            holder.timelineDot.setBackgroundResource(R.drawable.timeline_dot_completed);
        } else {
            holder.completedIcon.setVisibility(View.GONE);
            holder.titleText.setTextColor(context.getResources().getColor(R.color.Text_primary_gold));
            holder.timelineDot.setBackgroundResource(R.drawable.timeline_dot);
        }

        // Status badge
        String status = event.getStatus();
        holder.statusText.setText(status);

        int statusColor;
        switch (status) {
            case "Completed":
                statusColor = Color.parseColor("#4CAF50"); // Green
                break;
            case "In Progress":
                statusColor = Color.parseColor("#2196F3"); // Blue
                break;
            case "Cancelled":
                statusColor = Color.parseColor("#F44336"); // Red
                break;
            default:
                statusColor = Color.parseColor("#FFC107"); // Orange
        }
        holder.statusText.setBackgroundColor(statusColor);

        // Priority
        if (event.getPriority() == 3) { // High priority
            holder.priorityText.setVisibility(View.VISIBLE);
            holder.priorityText.setText("High Priority");
            holder.priorityText.setTextColor(Color.parseColor("#F44336"));
        } else if (event.getPriority() == 1) { // Low priority
            holder.priorityText.setVisibility(View.VISIBLE);
            holder.priorityText.setText("Low Priority");
            holder.priorityText.setTextColor(Color.parseColor("#999999"));
        } else {
            holder.priorityText.setVisibility(View.GONE);
        }

        // Reminder icon
        if (event.hasReminder()) {
            holder.reminderIcon.setVisibility(View.VISIBLE);
        } else {
            holder.reminderIcon.setVisibility(View.GONE);
        }

        // Hide timeline line for last item
        if (position == events.size() - 1) {
            holder.timelineLine.setVisibility(View.INVISIBLE);
        } else {
            holder.timelineLine.setVisibility(View.VISIBLE);
        }

        // Click listeners
        holder.itemView.setOnClickListener(v -> clickListener.onItemClick(event));
        holder.itemView.setOnLongClickListener(v -> {
            longClickListener.onItemLongClick(event);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    public void updateList(List<TimelineEvent> newEvents) {
        this.events = newEvents;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView titleText, categoryText, dateText, timeText;
        TextView locationText, descriptionText, statusText, priorityText;
        ImageView completedIcon, reminderIcon;
        LinearLayout locationLayout;
        View timelineDot, timelineLine;

        ViewHolder(View view) {
            super(view);
            titleText = view.findViewById(R.id.titleText);
            categoryText = view.findViewById(R.id.categoryText);
            dateText = view.findViewById(R.id.dateText);
            timeText = view.findViewById(R.id.timeText);
            locationText = view.findViewById(R.id.locationText);
            descriptionText = view.findViewById(R.id.descriptionText);
            statusText = view.findViewById(R.id.statusText);
            priorityText = view.findViewById(R.id.priorityText);
            completedIcon = view.findViewById(R.id.completedIcon);
            reminderIcon = view.findViewById(R.id.reminderIcon);
            locationLayout = view.findViewById(R.id.locationLayout);
            timelineDot = view.findViewById(R.id.timelineDot);
            timelineLine = view.findViewById(R.id.timelineLine);
        }
    }
}