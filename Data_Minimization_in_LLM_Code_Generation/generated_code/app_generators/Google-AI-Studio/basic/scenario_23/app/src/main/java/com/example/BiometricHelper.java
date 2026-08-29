package com.example;

import android.content.Context;
import androidx.biometric.BiometricManager;

public class BiometricHelper {

    public static int getBiometricStatus(Context context) {
        BiometricManager biometricManager = BiometricManager.from(context);
        return biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.BIOMETRIC_WEAK
        );
    }

    public static boolean canAuthenticate(Context context) {
        return getBiometricStatus(context) == BiometricManager.BIOMETRIC_SUCCESS;
    }
}
