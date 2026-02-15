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

/**
 * ParkAdapter displays a list of dog parks in a RecyclerView.
 * Supports both view-only mode (for ParksListFragment) and editable mode (for ProfileFragment).
 */
public class ParkAdapter extends RecyclerView.Adapter<ParkAdapter.ParkViewHolder> {

    // Constants
    private static final String SEPARATOR_AMENITIES = " • ";
    private static final String TEXT_WATER = "Water";
    private static final String TEXT_SHADE = "Shade";
    private static final String TEXT_FENCE = "Fence";
    private static final String TEXT_NO_AMENITIES = "No amenities listed";
    private static final String TEXT_NO_ADDRESS = "No address";

    // Data
    private List<Park> parkList;

    // Listeners
    private OnDeleteClickListener deleteListener;
    private OnItemClickListener itemClickListener;

    // State
    private boolean isEditable = false;

    /**
     * Interface for handling park deletion events.
     */
    public interface OnDeleteClickListener {
        void onDeleteClick(@NonNull Park park);
    }

    /**
     * Interface for handling park item click events.
     */
    public interface OnItemClickListener {
        void onItemClick(@NonNull Park park);
    }

    /**
     * Constructor initializes the adapter with an empty list.
     */
    public ParkAdapter() {
        this.parkList = new ArrayList<>();
    }

    /**
     * Sets the delete click listener.
     *
     * @param listener The listener to handle delete events
     */
    public void setOnDeleteListener(@Nullable OnDeleteClickListener listener) {
        this.deleteListener = listener;
    }

    /**
     * Sets the item click listener.
     *
     * @param listener The listener to handle item click events
     */
    public void setOnItemClickListener(@Nullable OnItemClickListener listener) {
        this.itemClickListener = listener;
    }

    /**
     * Sets whether the adapter is in editable mode (shows delete button).
     *
     * @param editable true to show delete button, false to hide it
     */
    public void setEditable(boolean editable) {
        if (this.isEditable != editable) {
            this.isEditable = editable;
            notifyDataSetChanged();
        }
    }

    /**
     * Updates the parks list using DiffUtil for efficient updates.
     *
     * @param newParks The new list of parks
     */
    public void setParks(@Nullable List<Park> newParks) {
        if (newParks == null) {
            newParks = new ArrayList<>();
        }

        // Use DiffUtil for efficient updates
        ParkDiffCallback diffCallback = new ParkDiffCallback(this.parkList, newParks);
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(diffCallback);

        this.parkList.clear();
        this.parkList.addAll(newParks);

        diffResult.dispatchUpdatesTo(this);
    }

    /**
     * Returns the park at the specified position.
     *
     * @param position The position of the park
     * @return The park at the position, or null if invalid position
     */
    @Nullable
    public Park getParkAt(int position) {
        if (position >= 0 && position < parkList.size()) {
            return parkList.get(position);
        }
        return null;
    }

    /**
     * Returns the current list of parks.
     *
     * @return A copy of the parks list
     */
    @NonNull
    public List<Park> getParks() {
        return new ArrayList<>(parkList);
    }

    /**
     * Checks if the adapter has any parks.
     *
     * @return true if empty, false otherwise
     */
    public boolean isEmpty() {
        return parkList.isEmpty();
    }

    @NonNull
    @Override
    public ParkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemParkBinding binding = ItemParkBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ParkViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ParkViewHolder holder, int position) {
        Park park = parkList.get(position);
        holder.bind(park, isEditable, deleteListener, itemClickListener);
    }

    @Override
    public int getItemCount() {
        return parkList.size();
    }

    /**
     * ViewHolder for park items.
     */
    static class ParkViewHolder extends RecyclerView.ViewHolder {
        private final ItemParkBinding binding;

        public ParkViewHolder(@NonNull ItemParkBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        /**
         * Binds park data to the view.
         *
         * @param park              The park to display
         * @param isEditable        Whether to show delete button
         * @param deleteListener    Listener for delete button clicks
         * @param itemClickListener Listener for item clicks
         */
        public void bind(@NonNull Park park,
                         boolean isEditable,
                         @Nullable OnDeleteClickListener deleteListener,
                         @Nullable OnItemClickListener itemClickListener) {
            // Set park name
            binding.tvParkName.setText(park.parkName != null ? park.parkName : "Unknown Park");

            // Set park address
            String address = park.address != null && !park.address.isEmpty()
                    ? park.address
                    : TEXT_NO_ADDRESS;
            binding.tvParkAddress.setText(address);

            // Set amenities
            String amenities = buildAmenitiesText(park);
            binding.tvAmenities.setText(amenities);

            // Show/hide delete button
            binding.btnDelete.setVisibility(isEditable ? View.VISIBLE : View.GONE);

            // Set up click listeners
            setupDeleteButton(park, deleteListener);
            setupItemClick(park, itemClickListener);
        }

        /**
         * Builds the amenities text based on park features.
         *
         * @param park The park
         * @return Formatted amenities string
         */
        @NonNull
        private String buildAmenitiesText(@NonNull Park park) {
            List<String> amenities = new ArrayList<>();

            if (park.hasWater) {
                amenities.add(TEXT_WATER);
            }
            if (park.hasShade) {
                amenities.add(TEXT_SHADE);
            }
            if (park.hasFence) {
                amenities.add(TEXT_FENCE);
            }

            if (amenities.isEmpty()) {
                return TEXT_NO_AMENITIES;
            }

            // Join with separator
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < amenities.size(); i++) {
                builder.append(amenities.get(i));
                if (i < amenities.size() - 1) {
                    builder.append(SEPARATOR_AMENITIES);
                }
            }

            return builder.toString();
        }

        /**
         * Sets up the delete button click listener.
         *
         * @param park           The park
         * @param deleteListener The delete listener
         */
        private void setupDeleteButton(@NonNull Park park,
                                       @Nullable OnDeleteClickListener deleteListener) {
            binding.btnDelete.setOnClickListener(v -> {
                if (deleteListener != null) {
                    deleteListener.onDeleteClick(park);
                }
            });
        }

        /**
         * Sets up the item click listener.
         *
         * @param park              The park
         * @param itemClickListener The item click listener
         */
        private void setupItemClick(@NonNull Park park,
                                    @Nullable OnItemClickListener itemClickListener) {
            binding.getRoot().setOnClickListener(v -> {
                if (itemClickListener != null) {
                    itemClickListener.onItemClick(park);
                }
            });
        }
    }

    /**
     * DiffUtil callback for efficient list updates.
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

            // Compare by ID
            if (oldPark.id != null && newPark.id != null) {
                return oldPark.id.equals(newPark.id);
            }

            return false;
        }

        @Override
        public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
            Park oldPark = oldList.get(oldItemPosition);
            Park newPark = newList.get(newItemPosition);

            // Compare all relevant fields
            return equals(oldPark.parkName, newPark.parkName) &&
                    equals(oldPark.address, newPark.address) &&
                    oldPark.hasWater == newPark.hasWater &&
                    oldPark.hasShade == newPark.hasShade &&
                    oldPark.hasFence == newPark.hasFence &&
                    oldPark.latitude == newPark.latitude &&
                    oldPark.longitude == newPark.longitude;
        }

        /**
         * Null-safe equals comparison.
         */
        private boolean equals(@Nullable Object a, @Nullable Object b) {
            if (a == null && b == null) return true;
            if (a == null || b == null) return false;
            return a.equals(b);
        }
    }
}
