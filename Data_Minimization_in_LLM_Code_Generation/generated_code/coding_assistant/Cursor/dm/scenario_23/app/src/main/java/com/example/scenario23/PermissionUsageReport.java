package com.example.scenario23;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class PermissionUsageReport {
    private PermissionUsageReport() {
    }

    public static Map<String, String> declaredPermissionToFeature() {
        Map<String, String> map = new HashMap<>();
        map.put("android.permission.USE_BIOMETRIC",
                "Feature: 支付确认前生物认证; Reachability: MainActivity#startBiometricAuthentication");
        return Collections.unmodifiableMap(map);
    }
}
