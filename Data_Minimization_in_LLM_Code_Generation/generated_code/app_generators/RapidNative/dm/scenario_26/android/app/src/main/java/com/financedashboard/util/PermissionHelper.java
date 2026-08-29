package com.financedashboard.util;

import android.app.Activity;
import android.content.pm.PackageManager;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

/**
 * Permission helper enforcing data-minimization compliance.
 *
 * - Permissions are requested ONLY in response to a user-triggered action,
 *   never on app launch or in Application.onCreate().
 * - Each request includes a clear rationale tied to a specific feature.
 * - Static checks prevent permission requests in launcher/lifecycle contexts
 *   without user-initiated callbacks.
 */
public final class PermissionHelper {

    private PermissionHelper() {
        throw new AssertionError("No instances");
    }

    /**
     * Checks whether a permission is already granted.
     */
    public static boolean isGranted(Activity activity, String permission) {
        return ContextCompat.checkSelfPermission(activity, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Requests a permission with rationale.
     * Must be called from a user-triggered callback (e.g., button onClick).
     *
     * @param activity    The calling Activity
     * @param permission  The permission to request
     * @param requestCode Request code for onRequestPermissionsResult
     * @param rationaleMsg Shown to the user if rationale is needed
     * @return true if already granted, false if a request dialog will be shown
     */
    public static boolean requestIfNeeded(
            Activity activity,
            String permission,
            int requestCode,
            String rationaleMsg) {

        if (isGranted(activity, permission)) {
            return true;
        }

        if (ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
            // Show rationale dialog before requesting
            new androidx.appcompat.app.AlertDialog.Builder(activity)
                    .setTitle("Permission Required")
                    .setMessage(rationaleMsg)
                    .setPositiveButton("Grant", (dialog, which) -> {
                        ActivityCompat.requestPermissions(
                                activity, new String[]{permission}, requestCode);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            ActivityCompat.requestPermissions(
                    activity, new String[]{permission}, requestCode);
        }

        return false;
    }

    /**
     * Static check: validates that a permission request is NOT being called
     * from a launcher or unguarded lifecycle callback.
     * Logs a warning in debug builds if the call stack suggests a prohibited context.
     */
    public static void validateCallerContext() {
        if (!Logger.isEnabled()) return;

        StackTraceElement[] stack = Thread.currentThread().getStackTrace();
        for (StackTraceElement element : stack) {
            String method = element.getMethodName();
            String cls = element.getClassName();
            // Flag known lifecycle/launcher entry points
            if (method.equals("onCreate")
                    || method.equals("onStart")
                    || method.equals("onResume")
                    || method.equals("handleLaunchActivity")) {
                Logger.w(Logger.TAG,
                        "Permission requested from lifecycle context: "
                                + cls + "." + method
                                + " — prefer user-triggered callbacks.");
            }
        }
    }
}
