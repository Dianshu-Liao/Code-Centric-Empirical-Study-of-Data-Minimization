package com.example.bugreporter.model;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * A single bug report payload.
 *
 * <p>Only data strictly required by the feature is bundled: the user's
 * feedback, minimal device metadata, a resettable install-scoped correlation
 * id and a creation timestamp. No unrelated attributes are attached.</p>
 */
public final class BugReport {

    public final String title;
    public final String description;
    public final String installId;
    public final DeviceInfo device;
    public final long createdAt;

    public BugReport(String title,
                     String description,
                     String installId,
                     DeviceInfo device,
                     long createdAt) {
        this.title = title;
        this.description = description;
        this.installId = installId;
        this.device = device;
        this.createdAt = createdAt;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        // Optional short summary; omit when empty rather than sending "".
        if (title != null && !title.isEmpty()) {
            json.put("title", title);
        }
        json.put("description", description);
        json.put("install_id", installId);
        json.put("created_at", createdAt);
        json.put("device", device.toJson());
        return json;
    }
}
