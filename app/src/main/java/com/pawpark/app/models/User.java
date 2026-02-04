package com.pawpark.app.models;

import java.util.ArrayList;
import java.util.List;

public class User {
    public String uid;
    public String userName;
    public String email;
    public String profileImage;
    // רשימות מאותחלות כדי למנוע NullPointerException
    public List<String> favoriteParks = new ArrayList<>();
    public List<String> myAddedParks = new ArrayList<>();

    // קונסטרקטור ריק - חובה עבור Firebase!
    public User() {
    }

    public User(String uid, String userName, String email) {
        this.uid = uid;
        this.userName = userName;
        this.email = email;
        this.profileImage = "";
        this.favoriteParks = new ArrayList<>();
        this.myAddedParks = new ArrayList<>();
    }
}