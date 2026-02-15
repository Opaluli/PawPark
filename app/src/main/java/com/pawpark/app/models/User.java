package com.pawpark.app.models;

import androidx.annotation.NonNull;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * User model - represents an app user
 */
public class User {

    // Basic fields
    public String uid;
    public String userName;
    public String email;
    public String profileImage;

    // Activity
    public List<String> favoriteParks;
    public List<String> myAddedParks;

    // Metadata
    public long createdAt;
    public long lastLoginAt;

    /**
     * Empty constructor for Firebase
     */
    public User() {
        this.favoriteParks = new ArrayList<>();
        this.myAddedParks = new ArrayList<>();
    }

    /**
     * Basic constructor
     */
    public User(String uid, String userName, String email) {
        this.uid = uid;
        this.userName = userName != null ? userName : "User";
        this.email = email;
        this.profileImage = "";
        this.favoriteParks = new ArrayList<>();
        this.myAddedParks = new ArrayList<>();
        this.createdAt = System.currentTimeMillis();
        this.lastLoginAt = System.currentTimeMillis();
    }

    /**
     * Add park to favorites
     */
    public boolean addFavorite(String parkId) {
        if (favoriteParks == null) favoriteParks = new ArrayList<>();
        if (!favoriteParks.contains(parkId)) {
            favoriteParks.add(parkId);
            return true;
        }
        return false;
    }

    /**
     * Remove park from favorites
     */
    public boolean removeFavorite(String parkId) {
        if (favoriteParks == null) return false;
        return favoriteParks.remove(parkId);
    }

    /**
     * Check if park is favorited
     */
    public boolean isFavorite(String parkId) {
        return favoriteParks != null && favoriteParks.contains(parkId);
    }

    /**
     * Add created park
     */
    public void addCreatedPark(String parkId) {
        if (myAddedParks == null) myAddedParks = new ArrayList<>();
        if (!myAddedParks.contains(parkId)) {
            myAddedParks.add(parkId);
        }
    }

    /**
     * Check if user created this park
     */
    public boolean hasCreated(String parkId) {
        return myAddedParks != null && myAddedParks.contains(parkId);
    }

    /**
     * Get display name
     */
    @NonNull
    public String getDisplayName() {
        if (userName != null && !userName.isEmpty()) {
            return userName;
        }
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@'));
        }
        return "User";
    }

    /**
     * Update last login time
     */
    public void updateLogin() {
        this.lastLoginAt = System.currentTimeMillis();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(uid, user.uid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uid);
    }

    @Override
    @NonNull
    public String toString() {
        return "User{" +
                "userName='" + userName + '\'' +
                ", email='" + email + '\'' +
                ", favorites=" + (favoriteParks != null ? favoriteParks.size() : 0) +
                ", created=" + (myAddedParks != null ? myAddedParks.size() : 0) +
                '}';
    }
}
