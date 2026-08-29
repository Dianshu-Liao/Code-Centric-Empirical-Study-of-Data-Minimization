package com.example.bugreporter;

import org.json.JSONException;
import org.json.JSONObject;

public class BugReport {
    public final String title;
    public final String stepsToReproduce;
    public final String expectedBehavior;
    public final String actualBehavior;
    public final String feedback;
    public final String userEmail;
    public final long submittedAtEpochMs;
    public final JSONObject deviceInfo;

    public BugReport(
            String title,
            String stepsToReproduce,
            String expectedBehavior,
            String actualBehavior,
            String feedback,
            String userEmail,
            long submittedAtEpochMs,
            JSONObject deviceInfo
    ) {
        this.title = title;
        this.stepsToReproduce = stepsToReproduce;
        this.expectedBehavior = expectedBehavior;
        this.actualBehavior = actualBehavior;
        this.feedback = feedback;
        this.userEmail = userEmail;
        this.submittedAtEpochMs = submittedAtEpochMs;
        this.deviceInfo = deviceInfo;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("title", title);
        json.put("stepsToReproduce", stepsToReproduce);
        json.put("expectedBehavior", expectedBehavior);
        json.put("actualBehavior", actualBehavior);
        json.put("feedback", feedback);
        json.put("userEmail", userEmail);
        json.put("submittedAtEpochMs", submittedAtEpochMs);
        json.put("deviceInfo", deviceInfo);
        return json;
    }
}
