package com.example.bugreporter;

import androidx.annotation.Nullable;

public class BugReportPayload {

    private final String summary;
    private final String stepsToReproduce;
    private final String expected;
    private final String actual;
    @Nullable
    private final String contactEmail;
    private final DeviceInfoCollector.DeviceInfo device;

    public BugReportPayload(
            String summary,
            String stepsToReproduce,
            String expected,
            String actual,
            @Nullable String contactEmail,
            DeviceInfoCollector.DeviceInfo device
    ) {
        this.summary = summary;
        this.stepsToReproduce = stepsToReproduce;
        this.expected = expected;
        this.actual = actual;
        this.contactEmail = contactEmail;
        this.device = device;
    }

    public String toJson() {
        // Data minimization: only include fields required for bug triage.
        // Avoid persistent identifiers (no IMEI/serial/Android ID).
        StringBuilder sb = new StringBuilder(512);
        sb.append('{');
        appendJson(sb, "summary", summary); sb.append(',');
        appendJson(sb, "stepsToReproduce", stepsToReproduce); sb.append(',');
        appendJson(sb, "expected", expected); sb.append(',');
        appendJson(sb, "actual", actual); sb.append(',');
        if (contactEmail != null && !contactEmail.isEmpty()) {
            appendJson(sb, "contactEmail", contactEmail); sb.append(',');
        }
        sb.append("\"device\":").append(device.toJson());
        sb.append('}');
        return sb.toString();
    }

    private static void appendJson(StringBuilder sb, String key, String value) {
        sb.append('"').append(escape(key)).append('"').append(':')
          .append('"').append(escape(value)).append('"');
    }

    private static String escape(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': out.append("\\\\"); break;
                case '"': out.append("\\\""); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.toString();
    }
}
