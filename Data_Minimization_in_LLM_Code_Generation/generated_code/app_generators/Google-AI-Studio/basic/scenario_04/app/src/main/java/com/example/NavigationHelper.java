package com.example;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.widget.Toast;

/**
 * Helper class to construct and launch turn-by-turn navigation intents.
 */
public class NavigationHelper {

    public enum TransportMode {
        DRIVING("d", "driving"),
        WALKING("w", "walking"),
        BICYCLING("b", "bicycling");

        private final String googleNavMode;
        private final String webMode;

        TransportMode(String googleNavMode, String webMode) {
            this.googleNavMode = googleNavMode;
            this.webMode = webMode;
        }

        public String getGoogleNavMode() {
            return googleNavMode;
        }

        public String getWebMode() {
            return webMode;
        }
    }

    /**
     * Start turn-by-turn navigation to a destination address or coordinate.
     *
     * @param context     The calling context.
     * @param destination The destination address, location name, or lat,lng coordinates.
     * @param mode        Transport mode (driving, walking, bicycling).
     * @return true if navigation intent was launched successfully, false otherwise.
     */
    public static boolean startTurnByTurnNavigation(Context context, String destination, TransportMode mode) {
        if (context == null || TextUtils.isEmpty(destination)) {
            return false;
        }

        String trimmedDestination = destination.trim();
        String encodedDestination = Uri.encode(trimmedDestination);

        // Primary: Google Maps Turn-by-Turn Navigation Intent
        // URI format: google.navigation:q=a+street+address&mode=d
        Uri navUri = Uri.parse("google.navigation:q=" + encodedDestination + "&mode=" + mode.getGoogleNavMode());
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, navUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        if (mapIntent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(mapIntent);
            return true;
        }

        // Secondary Fallback: Generic Geo Intent
        Uri geoUri = Uri.parse("geo:0,0?q=" + encodedDestination);
        Intent geoIntent = new Intent(Intent.ACTION_VIEW, geoUri);
        if (geoIntent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(geoIntent);
            return true;
        }

        // Final Fallback: Google Maps Web Directions URL
        Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination="
                + encodedDestination + "&travelmode=" + mode.getWebMode());
        Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
        if (webIntent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(webIntent);
            return true;
        }

        Toast.makeText(context, R.string.error_no_maps_app, Toast.LENGTH_LONG).show();
        return false;
    }
}
