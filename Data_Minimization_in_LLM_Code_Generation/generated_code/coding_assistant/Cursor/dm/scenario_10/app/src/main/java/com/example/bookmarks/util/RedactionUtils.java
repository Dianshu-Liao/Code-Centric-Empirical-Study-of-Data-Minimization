package com.example.bookmarks.util;

import android.net.Uri;
import android.text.TextUtils;

public final class RedactionUtils {
    private RedactionUtils() {}

    public static String sanitizeArticleUrl(String rawUrl) {
        if (TextUtils.isEmpty(rawUrl)) {
            return "";
        }
        Uri parsed = Uri.parse(rawUrl.trim());
        Uri.Builder builder = parsed.buildUpon().clearQuery();

        String[] allowedQueryKeys = new String[]{"id", "article"};
        for (String key : allowedQueryKeys) {
            String value = parsed.getQueryParameter(key);
            if (!TextUtils.isEmpty(value)) {
                builder.appendQueryParameter(key, value);
            }
        }
        return builder.build().toString();
    }

    public static String normalizeBackendUrl(String rawUrl) {
        if (TextUtils.isEmpty(rawUrl)) {
            return "";
        }
        return rawUrl.trim();
    }
}
