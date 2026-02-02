package com.pawpark.app.models;

/**
 * Model class representing a User.
 * This structure matches the "Users" branch in Firebase Realtime Database.
 */
public class User {
    public String uid;
    public String userName;
    public String email;
    public String profileImage;

    // Default constructor is required for Firebase's DataSnapshot.getValue(User.class)
    public User() {
    }

    public User(String uid, String userName, String email) {
        this.uid = uid;
        this.userName = userName;
        this.email = email;
        this.profileImage = ""; // Initialize with empty string
    }
}