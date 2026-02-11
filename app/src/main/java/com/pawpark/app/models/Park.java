package com.pawpark.app.models;

import java.util.ArrayList;
import java.util.List;

public class Park {
    public String id;
    public String parkName;
    public String address;
    public double latitude;
    public double longitude;

    // מאפיינים (תואמים לצ'קבוקסים ב-XML)
    public boolean hasWater;
    public boolean hasShade;
    public boolean hasFence;

    public String imageUrl;
    public String creatorId;

    // קונסטרקטור ריק (חובה ל-Firebase)
    public Park() {
    }

    public Park(String id, String parkName, String address, double latitude, double longitude) {
        this.id = id;
        this.parkName = parkName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.hasWater = false; // ערך ברירת מחדל
        this.hasShade = false;
        this.hasFence = false;
    }
}