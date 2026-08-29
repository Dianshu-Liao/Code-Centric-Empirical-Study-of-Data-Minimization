package com.example.profilesync;

import org.json.JSONException;
import org.json.JSONObject;

public class UserProfile {
    private final String name;
    private final String email;
    private final String phone;
    private final String city;
    private final String bio;

    public UserProfile(String name, String email, String phone, String city, String bio) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.city = city;
        this.bio = bio;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getCity() {
        return city;
    }

    public String getBio() {
        return bio;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("name", name);
        json.put("email", email);
        json.put("phone", phone);
        json.put("city", city);
        json.put("bio", bio);
        return json;
    }
}
