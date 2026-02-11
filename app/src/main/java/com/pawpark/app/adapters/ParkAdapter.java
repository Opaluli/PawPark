package com.pawpark.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.pawpark.app.databinding.ItemParkBinding;
import com.pawpark.app.models.Park;
import java.util.ArrayList;
import java.util.List;

public class ParkAdapter extends RecyclerView.Adapter<ParkAdapter.ParkViewHolder> {

    private List<Park> parkList = new ArrayList<>();
    private OnDeleteClickListener deleteListener;
    private boolean isEditable = false; // Flag to show/hide delete button

    // Interface for click events
    public interface OnDeleteClickListener {
        void onDeleteClick(Park park);
    }

    public void setOnDeleteListener(OnDeleteClickListener listener) {
        this.deleteListener = listener;
    }

    // Call this with 'true' when using adapter in ProfileFragment
    public void setEditable(boolean editable) {
        this.isEditable = editable;
    }

    public void setParks(List<Park> parks) {
        this.parkList = parks;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ParkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemParkBinding binding = ItemParkBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ParkViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ParkViewHolder holder, int position) {
        Park park = parkList.get(position);

        // Show/Hide delete button based on 'isEditable'
        if (isEditable) {
            holder.binding.btnDelete.setVisibility(View.VISIBLE);
        } else {
            holder.binding.btnDelete.setVisibility(View.GONE);
        }

        holder.bind(park, deleteListener);
    }

    @Override
    public int getItemCount() {
        return parkList.size();
    }

    static class ParkViewHolder extends RecyclerView.ViewHolder {
        final ItemParkBinding binding;

        public ParkViewHolder(ItemParkBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Park park, OnDeleteClickListener listener) {
            binding.tvParkName.setText(park.parkName);
            binding.tvParkAddress.setText(park.address);

            // Build amenities text
            StringBuilder info = new StringBuilder();
            if(park.hasWater) info.append("Water ");
            if(park.hasShade) info.append("• Shade ");
            binding.tvAmenities.setText(info.toString());

            // Handle delete click
            binding.btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(park);
                }
            });
        }
    }
}