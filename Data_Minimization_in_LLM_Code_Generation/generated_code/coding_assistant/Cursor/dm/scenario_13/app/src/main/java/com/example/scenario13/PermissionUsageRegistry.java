package com.example.scenario13;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class PermissionUsageRegistry {
    private PermissionUsageRegistry() {
    }

    public static Map<String, String> declaredPermissionReasons() {
        Map<String, String> reasons = new HashMap<>();
        reasons.put("android.permission.INTERNET", "Required by AuthApiClient.login() for HTTPS authentication API calls.");
        return Collections.unmodifiableMap(reasons);
    }
}
