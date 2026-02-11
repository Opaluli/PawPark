package com.pawpark.app.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.pawpark.app.databinding.ItemParkBinding;
import com.pawpark.app.models.Park;
import java.util.ArrayList;
import java.util.List;

public class ParkAdapter extends RecyclerView.Adapter<ParkAdapter.ParkViewHolder> {

    private List<Park> parkList = new ArrayList<>();

    // Method to update data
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
        holder.bind(park);
    }

    @Override
    public int getItemCount() {
        return parkList.size();
    }

    static class ParkViewHolder extends RecyclerView.ViewHolder {
        private final ItemParkBinding binding;

        public ParkViewHolder(ItemParkBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Park park) {
            binding.tvParkName.setText(park.parkName);
            binding.tvParkAddress.setText(park.address);

            // Build amenities string
            StringBuilder amenities = new StringBuilder();
            if (park.hasWater) amenities.append("Water ");
            if (park.hasShade) amenities.append("• Shade ");
            if (park.hasFence) amenities.append("• Fenced");

            binding.tvAmenities.setText(amenities.toString());
        }
    }
}