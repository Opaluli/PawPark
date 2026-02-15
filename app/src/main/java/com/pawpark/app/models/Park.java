package com.pawpark.app.models;

import androidx.annotation.NonNull;
import java.util.Objects;

/**
 * Park model - represents a dog park
 */
public class Park {

    // Basic fields
    public String id;
    public String parkName;
    public String address;
    public double latitude;
    public double longitude;

    // Amenities
    public boolean hasWater;
    public boolean hasShade;
    public boolean hasFence;

    // Metadata
    public String imageUrl;
    public String creatorId;
    public long createdAt;

    /**
     * Empty constructor for Firebase
     */
    public Park() {
    }

    /**
     * Basic constructor
     */
    public Park(String parkName, String address, double latitude, double longitude) {
        this.parkName = parkName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.imageUrl = "";
        this.createdAt = System.currentTimeMillis();
    }

    /**
     * Constructor with ID
     */
    public Park(String id, String parkName, String address, double latitude, double longitude) {
        this.id = id;
        this.parkName = parkName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.imageUrl = "";
        this.createdAt = System.currentTimeMillis();
    }

    /**
     * Full constructor
     */
    public Park(String id, String parkName, String address, double latitude, double longitude,
                boolean hasWater, boolean hasShade, boolean hasFence, String imageUrl, String creatorId) {
        this.id = id;
        this.parkName = parkName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.hasWater = hasWater;
        this.hasShade = hasShade;
        this.hasFence = hasFence;
        this.imageUrl = imageUrl != null ? imageUrl : "";
        this.creatorId = creatorId;
        this.createdAt = System.currentTimeMillis();
    }

    /**
     * Check if coordinates are valid
     */
    public boolean isValidLocation() {
        return latitude >= -90 && latitude <= 90 &&
                longitude >= -180 && longitude <= 180;
    }

    /**
     * Count amenities
     */
    public int amenityCount() {
        int count = 0;
        if (hasWater) count++;
        if (hasShade) count++;
        if (hasFence) count++;
        return count;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Park park = (Park) o;
        return Objects.equals(id, park.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    @NonNull
    public String toString() {
        return "Park{" +
                "parkName='" + parkName + '\'' +
                ", address='" + address + '\'' +
                ", amenities=" + amenityCount() +
                '}';
    }
}
