package com.example.bugreporter.report;

import com.example.bugreporter.util.Json;

public final class BugReport {
    public String email;
    public String subject;
    public String description;
    public String stepsToReproduce;
    public String expectedResult;
    public String actualResult;
    public String logs;
    public DeviceInfo device;

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"email\":").append(Json.q(email)).append(",");
        sb.append("\"subject\":").append(Json.q(subject)).append(",");
        sb.append("\"description\":").append(Json.q(description)).append(",");
        sb.append("\"stepsToReproduce\":").append(Json.q(stepsToReproduce)).append(",");
        sb.append("\"expectedResult\":").append(Json.q(expectedResult)).append(",");
        sb.append("\"actualResult\":").append(Json.q(actualResult)).append(",");
        sb.append("\"logs\":").append(Json.q(logs)).append(",");
        sb.append("\"device\":").append(device != null ? device.toJsonObject() : "null");
        sb.append("}");
        return sb.toString();
    }
}
