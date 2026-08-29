package com.example.scenario21.compliance;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class PermissionCompliance {
    private PermissionCompliance() {
    }

    public static Map<String, String> declaredPermissionToFeatureMap() {
        Map<String, String> mapping = new HashMap<>();
        mapping.put(
                "android.permission.USE_BIOMETRIC",
                "BiometricPrompt identity verification for local session creation"
        );
        return Collections.unmodifiableMap(mapping);
    }
}
