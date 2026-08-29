package com.example.profilecloudsync.model;

import org.json.JSONException;
import org.json.JSONObject;

public class UserProfile {
    private final String fullName;
    private final String email;
    private final String company;
    private final long updatedAtEpochMs;

    public UserProfile(String fullName, String email, String company, long updatedAtEpochMs) {
        this.fullName = fullName;
        this.email = email;
        this.company = company;
        this.updatedAtEpochMs = updatedAtEpochMs;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getCompany() {
        return company;
    }

    public long getUpdatedAtEpochMs() {
        return updatedAtEpochMs;
    }

    public JSONObject toSyncJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("full_name", fullName);
        jsonObject.put("email", email);
        jsonObject.put("company", company);
        return jsonObject;
    }

    public JSONObject toLocalJson() throws JSONException {
        JSONObject jsonObject = toSyncJson();
        jsonObject.put("updated_at_ms", updatedAtEpochMs);
        return jsonObject;
    }

    public static UserProfile fromLocalJson(JSONObject jsonObject) {
        String fullName = jsonObject.optString("full_name", "");
        String email = jsonObject.optString("email", "");
        String company = jsonObject.optString("company", "");
        long updatedAtMs = jsonObject.optLong("updated_at_ms", 0L);
        return new UserProfile(fullName, email, company, updatedAtMs);
    }
}
