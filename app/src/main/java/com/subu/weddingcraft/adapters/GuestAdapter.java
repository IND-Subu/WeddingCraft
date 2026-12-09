package com.subu.weddingcraft.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.subu.weddingcraft.R;
import com.subu.weddingcraft.models.Guest;

import java.util.List;

public class GuestAdapter extends RecyclerView.Adapter<GuestAdapter.ViewHolder> {
    private final Context context;
    private List<Guest> guests;
    private final OnItemClickListener clickListener;
    private final OnItemLongClickListener longClickListener;

    public interface OnItemClickListener {
        void onItemClick(Guest guest);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Guest guest);
    }

    public GuestAdapter(Context context, List<Guest> guests,
                        OnItemClickListener clickListener,
                        OnItemLongClickListener longClickListener) {
        this.context = context;
        this.guests = guests;
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_guest, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Guest guest = guests.get(position);

        holder.nameText.setText(guest.getName());
        holder.categoryText.setText(guest.getCategory() != null ? guest.getCategory() : "General");
        holder.sideText.setText(guest.getSide() != null ? guest.getSide() : "Both");

        // Guest count
        int count = guest.getGuestCount();
        holder.guestCountText.setText(count + (count == 1 ? " guest" : " guests"));

        // RSVP status
        String status = guest.getRsvpStatus();
        holder.rsvpText.setText(status);

        // Set RSVP badge color
        int backgroundColor;
        switch (status) {
            case "Confirmed":
                backgroundColor = Color.parseColor("#4CAF50"); // Green
                break;
            case "Declined":
                backgroundColor = Color.parseColor("#F44336"); // Red
                break;
            default:
                backgroundColor = Color.parseColor("#FFC107"); // Orange
        }
        holder.rsvpText.setBackgroundColor(backgroundColor);

        // Click listeners
        holder.itemView.setOnClickListener(v -> clickListener.onItemClick(guest));
        holder.itemView.setOnLongClickListener(v -> {
            longClickListener.onItemLongClick(guest);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return guests.size();
    }

    public void updateList(List<Guest> newGuests) {
        this.guests = newGuests;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nameText, categoryText, sideText, guestCountText, rsvpText;

        ViewHolder(View view) {
            super(view);
            nameText = view.findViewById(R.id.nameText);
            categoryText = view.findViewById(R.id.categoryText);
            sideText = view.findViewById(R.id.sideText);
            guestCountText = view.findViewById(R.id.guestCountText);
            rsvpText = view.findViewById(R.id.rsvpText);
        }
    }
}