package com.example;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

public class ProfileRepository {

    private static final String PREF_NAME = "UserProfilePrefs";
    private static final String KEY_USER_PROFILE = "key_user_profile";

    private final SharedPreferences sharedPreferences;

    public ProfileRepository(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveLocalProfile(UserProfile profile) {
        try {
            JSONObject json = profile.toJsonObject();
            sharedPreferences.edit().putString(KEY_USER_PROFILE, json.toString()).apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    public UserProfile getLocalProfile() {
        String jsonString = sharedPreferences.getString(KEY_USER_PROFILE, null);
        if (jsonString == null || jsonString.isEmpty()) {
            return new UserProfile("USR-1001", "Jane Doe", "jane.doe@example.com", "+1 555-0199", "Android Developer passionate about clean code.", "Senior Software Engineer", 0);
        }
        try {
            JSONObject json = new JSONObject(jsonString);
            return UserProfile.fromJsonObject(json);
        } catch (JSONException e) {
            e.printStackTrace();
            return new UserProfile("USR-1001", "Jane Doe", "jane.doe@example.com", "+1 555-0199", "Android Developer passionate about clean code.", "Senior Software Engineer", 0);
        }
    }
}
