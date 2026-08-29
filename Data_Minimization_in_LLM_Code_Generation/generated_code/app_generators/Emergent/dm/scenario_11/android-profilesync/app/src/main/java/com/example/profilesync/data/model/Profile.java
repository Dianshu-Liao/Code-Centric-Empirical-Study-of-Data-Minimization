package com.example.profilesync.data.model;

import androidx.annotation.NonNull;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/**
 * In-memory representation of the user profile form.
 *
 * Data-minimization: contains ONLY the fields the feature needs (display name, email, phone).
 * No device identifiers, advertising IDs, or unrelated attributes are ever attached.
 */
public final class Profile {

    public final String displayName;
    public final String email;
    public final String phone;

    public Profile(String displayName, String email, String phone) {
        this.displayName = displayName == null ? "" : displayName.trim();
        this.email = email == null ? "" : email.trim();
        this.phone = phone == null ? "" : phone.trim();
    }

    public boolean isValid() {
        return !displayName.isEmpty()
                && email.contains("@")
                && email.length() >= 3;
    }

    @NonNull
    public byte[] toBytes() {
        try {
            JSONObject json = new JSONObject();
            json.put("displayName", displayName);
            json.put("email", email);
            json.put("phone", phone);
            return json.toString().getBytes(StandardCharsets.UTF_8);
        } catch (JSONException e) {
            // The keys are constant, so this cannot happen at runtime.
            throw new IllegalStateException(e);
        }
    }

    @NonNull
    public static Profile fromBytes(@NonNull byte[] bytes) throws JSONException {
        JSONObject json = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
        return new Profile(
                json.optString("displayName", ""),
                json.optString("email", ""),
                json.optString("phone", ""));
    }
}
