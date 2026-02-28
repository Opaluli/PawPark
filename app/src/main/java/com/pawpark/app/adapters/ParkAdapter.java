package com.pawpark.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.pawpark.app.databinding.ItemParkBinding;
import com.pawpark.app.models.Park;

import java.util.ArrayList;
import java.util.List;

public class ParkAdapter extends RecyclerView.Adapter<ParkAdapter.ParkViewHolder> {

    private static final String SEPARATOR_AMENITIES = " • ";
    private static final String TEXT_WATER = "Water";
    private static final String TEXT_SHADE = "Shade";
    private static final String TEXT_FENCE = "Fence";
    private static final String TEXT_NO_AMENITIES = "No amenities listed";
    private static final String TEXT_NO_ADDRESS = "No address";

    private final List<Park> parkList;
    private OnDeleteClickListener deleteListener;
    private OnItemClickListener itemClickListener;
    private boolean isEditable = false;

    public interface OnDeleteClickListener {
        void onDeleteClick(@NonNull Park park);
    }

    public interface OnItemClickListener {
        void onItemClick(@NonNull Park park);
    }

    public ParkAdapter() {
        this.parkList = new ArrayList<>();
    }

    public void setOnDeleteListener(@Nullable OnDeleteClickListener listener) {
        this.deleteListener = listener;
    }

    public void setOnItemClickListener(@Nullable OnItemClickListener listener) {
        this.itemClickListener = listener;
    }

    public void setEditable(boolean editable) {
        if (this.isEditable != editable) {
            this.isEditable = editable;
            notifyDataSetChanged();
        }
    }

    public void setParks(@Nullable List<Park> newParks) {
        if (newParks == null) {
            newParks = new ArrayList<>();
        }

        ParkDiffCallback diffCallback = new ParkDiffCallback(this.parkList, newParks);
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(diffCallback);

        this.parkList.clear();
        this.parkList.addAll(newParks);
        diffResult.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public ParkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemParkBinding binding = ItemParkBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ParkViewHolder(binding, deleteListener, itemClickListener);
    }

    @Override
    public void onBindViewHolder(@NonNull ParkViewHolder holder, int position) {
        holder.bind(parkList.get(position), isEditable);
    }

    @Override
    public int getItemCount() {
        return parkList.size();
    }

    /**
     * ViewHolder חסכוני בזיכרון (Production Ready)
     */
    class ParkViewHolder extends RecyclerView.ViewHolder {
        private final ItemParkBinding binding;

        public ParkViewHolder(@NonNull ItemParkBinding binding,
                              @Nullable OnDeleteClickListener deleteListener,
                              @Nullable OnItemClickListener itemClickListener) {
            super(binding.getRoot());
            this.binding = binding;

            // מאזין המחיקה מוגדר פעם אחת בלבד בזיכרון
            binding.btnDelete.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && deleteListener != null) {
                    deleteListener.onDeleteClick(parkList.get(position));
                }
            });

            // מאזין הלחיצה על הפריט מוגדר פעם אחת בלבד בזיכרון
            binding.getRoot().setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && itemClickListener != null) {
                    itemClickListener.onItemClick(parkList.get(position));
                }
            });
        }

        public void bind(@NonNull Park park, boolean isEditable) {
            binding.tvParkName.setText(park.parkName != null ? park.parkName : "Unknown Park");

            String address = park.address != null && !park.address.isEmpty() ? park.address : TEXT_NO_ADDRESS;
            binding.tvParkAddress.setText(address);

            binding.tvAmenities.setText(buildAmenitiesText(park));
            binding.btnDelete.setVisibility(isEditable ? View.VISIBLE : View.GONE);
        }

        @NonNull
        private String buildAmenitiesText(@NonNull Park park) {
            List<String> amenities = new ArrayList<>();
            if (park.hasWater) amenities.add(TEXT_WATER);
            if (park.hasShade) amenities.add(TEXT_SHADE);
            if (park.hasFence) amenities.add(TEXT_FENCE);

            if (amenities.isEmpty()) return TEXT_NO_AMENITIES;

            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < amenities.size(); i++) {
                builder.append(amenities.get(i));
                if (i < amenities.size() - 1) builder.append(SEPARATOR_AMENITIES);
            }
            return builder.toString();
        }
    }

    /**
     * מחלקת ה-DiffUtil שהייתה חסרה לך
     */
    private static class ParkDiffCallback extends DiffUtil.Callback {
        private final List<Park> oldList;
        private final List<Park> newList;

        public ParkDiffCallback(@NonNull List<Park> oldList, @NonNull List<Park> newList) {
            this.oldList = oldList;
            this.newList = newList;
        }

        @Override
        public int getOldListSize() {
            return oldList.size();
        }

        @Override
        public int getNewListSize() {
            return newList.size();
        }

        @Override
        public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
            Park oldPark = oldList.get(oldItemPosition);
            Park newPark = newList.get(newItemPosition);

            if (oldPark.id != null && newPark.id != null) {
                return oldPark.id.equals(newPark.id);
            }
            return false;
        }

        @Override
        public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
            Park oldPark = oldList.get(oldItemPosition);
            Park newPark = newList.get(newItemPosition);

            return equals(oldPark.parkName, newPark.parkName) &&
                    equals(oldPark.address, newPark.address) &&
                    oldPark.hasWater == newPark.hasWater &&
                    oldPark.hasShade == newPark.hasShade &&
                    oldPark.hasFence == newPark.hasFence &&
                    oldPark.latitude == newPark.latitude &&
                    oldPark.longitude == newPark.longitude;
        }

        private boolean equals(@Nullable Object a, @Nullable Object b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.equals(b);
        }
    }
}