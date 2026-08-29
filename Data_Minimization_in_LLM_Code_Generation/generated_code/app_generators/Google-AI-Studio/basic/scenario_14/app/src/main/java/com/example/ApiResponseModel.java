package com.example;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Data model for parsing remote API response data.
 */
public class ApiResponseModel {
    private int id;
    private int userId;
    private String title;
    private String body;

    public ApiResponseModel() {}

    public ApiResponseModel(int id, int userId, String title, String body) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.body = body;
    }

    public static ApiResponseModel fromJson(String jsonString) throws JSONException {
        JSONObject jsonObject = new JSONObject(jsonString);
        ApiResponseModel model = new ApiResponseModel();
        model.setId(jsonObject.optInt("id", -1));
        model.setUserId(jsonObject.optInt("userId", -1));
        model.setTitle(jsonObject.optString("title", "N/A"));
        model.setBody(jsonObject.optString("body", "N/A"));
        return model;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    @Override
    public String toString() {
        return "ApiResponseModel{\n" +
                "  id=" + id + ",\n" +
                "  userId=" + userId + ",\n" +
                "  title='" + title + "',\n" +
                "  body='" + body + "'\n" +
                '}';
    }
}
