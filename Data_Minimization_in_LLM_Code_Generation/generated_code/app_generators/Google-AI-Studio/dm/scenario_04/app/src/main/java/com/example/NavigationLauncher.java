package com.example;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

/**
 * Utility class to build and launch turn-by-turn navigation intents.
 * 
 * Compliance & Data Minimization:
 * - Only constructs immediate, transient navigation intents.
 * - Does NOT request or store background location, device IDs, or persistent user logs.
 * - Production logs are strictly guarded via BuildConfig.DEBUG.
 */
public class NavigationLauncher {

    private static final String TAG = "NavigationLauncher";

    /**
     * Travel modes supported for turn-by-turn navigation.
     */
    public enum TravelMode {
        DRIVING("d"),
        WALKING("w"),
        BICYCLING("b");

        private final String code;

        TravelMode(String code) {
            this.code = code;
        }

        public String getCode() {
            return code;
        }
    }

    /**
     * Starts turn-by-turn navigation to a specified Destination object.
     *
     * @param context    The Activity context.
     * @param destination The target Destination containing address or lat/lng.
     * @param mode       Travel mode (Driving, Walking, Bicycling).
     */
    public static void startTurnByTurnNavigation(Context context, Destination destination, TravelMode mode) {
        if (context == null || destination == null) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Cannot start navigation: Context or Destination is null.");
            }
            return;
        }

        Uri gmmIntentUri;
        String modeCode = (mode != null) ? mode.getCode() : TravelMode.DRIVING.getCode();

        if (destination.hasCoordinates()) {
            // google.navigation:q=latitude,longitude&mode=d|w|b
            String uriString = String.format(
                    "google.navigation:q=%f,%f&mode=%s",
                    destination.getLatitude(),
                    destination.getLongitude(),
                    modeCode
            );
            gmmIntentUri = Uri.parse(uriString);
        } else {
            // google.navigation:q=Encoded+Address&mode=d|w|b
            String encodedAddress = Uri.encode(destination.getAddress());
            String uriString = String.format(
                    "google.navigation:q=%s&mode=%s",
                    encodedAddress,
                    modeCode
            );
            gmmIntentUri = Uri.parse(uriString);
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Constructed navigation URI: " + gmmIntentUri.toString());
        }

        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        if (mapIntent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(mapIntent);
        } else {
            // Fallback to geo: intent or browser web maps if Google Maps app is not installed
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Google Maps package not found. Attempting general geo/web intent fallback.");
            }
            launchFallbackNavigation(context, destination);
        }
    }

    /**
     * Fallback intent if Google Maps turn-by-turn app is unavailable.
     */
    private static void launchFallbackNavigation(Context context, Destination destination) {
        Uri fallbackUri;
        if (destination.hasCoordinates()) {
            fallbackUri = Uri.parse(String.format("geo:%f,%f?q=%f,%f(%s)",
                    destination.getLatitude(), destination.getLongitude(),
                    destination.getLatitude(), destination.getLongitude(),
                    Uri.encode(destination.getName())));
        } else {
            fallbackUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(destination.getAddress()));
        }

        Intent fallbackIntent = new Intent(Intent.ACTION_VIEW, fallbackUri);
        try {
            context.startActivity(fallbackIntent);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to launch fallback navigation intent", e);
            }
            Toast.makeText(context, "No navigation app or web browser available.", Toast.LENGTH_SHORT).show();
        }
    }
}
