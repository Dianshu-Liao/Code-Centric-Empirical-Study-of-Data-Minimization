package com.example.navigationapp;

import android.location.Location;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Manages turn-by-turn navigation state.
 *
 * Data minimization practices:
 * - Route steps are held in-memory only and discarded when navigation ends.
 * - No location history is retained beyond what is needed for the current step.
 * - The last known location is replaced, not accumulated.
 * - Debug logging is gated behind BuildConfig.DEBUG_LOG.
 */
public final class NavigationManager {

    private static final String TAG = "NavigationManager";

    // Threshold in meters for considering a waypoint "reached."
    private static final double WAYPOINT_PROXIMITY_M = 25.0;

    // Earth's mean radius in meters for Haversine distance calculation.
    private static final double EARTH_RADIUS_M = 6_371_000.0;

    /** Predefined route steps for a demo turn-by-turn experience. */
    private final List<DirectionStep> steps;

    /** Index into {@link #steps} of the next maneuver the user should take. */
    private int currentStepIndex;

    /** The user's last known location (ephemeral — never persisted). */
    @Nullable private Location lastLocation;

    /** Total route distance in meters (computed once from the step list). */
    private final double totalDistanceMeters;

    /** Accumulated distance the user has traveled along the route. */
    private double distanceTraveledMeters;

    @Nullable private OnNavigationUpdateListener listener;
    private boolean isNavigating;

    public interface OnNavigationUpdateListener {
        /** Called when the current step changes. */
        void onStepChanged(@NonNull DirectionStep nextStep);

        /** Called when the user reaches the destination. */
        void onArrived();

        /**
         * Called with progress values for UI updates.
         * @param remainingMeters  distance remaining in meters
         * @param fractionComplete 0.0 to 1.0
         */
        void onProgressUpdate(double remainingMeters, double fractionComplete);
    }

    /**
     * Creates a NavigationManager with a predefined demo route.
     */
    public NavigationManager() {
        this.steps = buildDemoRoute();
        this.currentStepIndex = 0;
        this.totalDistanceMeters = steps.isEmpty()
                ? 0.0
                : steps.get(steps.size() - 1).cumulativeDistanceMeters;
        this.distanceTraveledMeters = 0.0;
    }

    /**
     * Builds a demo route — a sequence of turn-by-turn steps.
     * In a production app this would come from a directions API
     * (e.g., Google Maps Directions API).
     */
    private static List<DirectionStep> buildDemoRoute() {
        List<DirectionStep> list = new ArrayList<>(8);

        // Starting point: ~37.4220, -122.0841 (Googleplex area)
        list.add(new DirectionStep(
                "Head north on Amphitheatre Pkwy",
                150.0, 150.0,
                37.4233, -122.0841,
                "straight", 20));

        list.add(new DirectionStep(
                "Turn right onto Charleston Rd",
                320.0, 470.0,
                37.4241, -122.0857,
                "right", 45));

        list.add(new DirectionStep(
                "Continue straight on Charleston Rd",
                500.0, 970.0,
                37.4246, -122.0805,
                "straight", 60));

        list.add(new DirectionStep(
                "Turn left onto Shoreline Blvd",
                280.0, 1250.0,
                37.4260, -122.0780,
                "left", 40));

        list.add(new DirectionStep(
                "Turn right at the roundabout onto Garcia Ave",
                400.0, 1650.0,
                37.4265, -122.0740,
                "right", 55));

        list.add(new DirectionStep(
                "Continue straight on Garcia Ave",
                350.0, 2000.0,
                37.4280, -122.0720,
                "straight", 50));

        list.add(new DirectionStep(
                "Turn left into the destination",
                200.0, 2200.0,
                37.4295, -122.0705,
                "left", 30));

        list.add(new DirectionStep(
                "You have arrived at your destination",
                50.0, 2250.0,
                37.4298, -122.0700,
                "arrive", 10));

        return Collections.unmodifiableList(list);
    }

    // ----- Public API -----

    /**
     * Starts navigation tracking. Must be called after the user grants location
     * permission and before feeding location updates.
     */
    public void start(@NonNull OnNavigationUpdateListener listener) {
        this.listener = listener;
        this.isNavigating = true;
        this.currentStepIndex = 0;
        this.distanceTraveledMeters = 0.0;

        // Notify UI of the first step.
        if (!steps.isEmpty()) {
            listener.onStepChanged(steps.get(0));
            listener.onProgressUpdate(totalDistanceMeters, 0.0);
        }

        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Navigation started — "
                    + steps.size() + " steps, total distance: "
                    + totalDistanceMeters + " m");
        }
    }

    /**
     * Feeds a new location fix into the navigation engine.
     * Called by LocationProvider each second during active navigation.
     */
    public void onLocationUpdate(@NonNull Location location) {
        if (!isNavigating || steps.isEmpty()) return;

        Location prev = lastLocation;
        lastLocation = location;

        if (prev != null) {
            double segmentMeters = haversineDistance(
                    prev.getLatitude(), prev.getLongitude(),
                    location.getLatitude(), location.getLongitude());
            distanceTraveledMeters += segmentMeters;
        }

        // Check if we have reached the next waypoint.
        while (currentStepIndex < steps.size()) {
            DirectionStep target = steps.get(currentStepIndex);
            double distToTarget = haversineDistance(
                    location.getLatitude(), location.getLongitude(),
                    target.latitude, target.longitude);

            if (distToTarget <= WAYPOINT_PROXIMITY_M) {
                currentStepIndex++;

                if (currentStepIndex >= steps.size()) {
                    // Arrived at final destination.
                    isNavigating = false;
                    OnNavigationUpdateListener l = listener;
                    if (l != null) {
                        l.onArrived();
                    }
                    if (BuildConfig.DEBUG_LOG) {
                        Log.d(TAG, "Destination reached");
                    }
                    return;
                }

                // Advance to next step.
                OnNavigationUpdateListener l = listener;
                if (l != null) {
                    l.onStepChanged(steps.get(currentStepIndex));
                }
            } else {
                break; // Still approaching the current waypoint.
            }
        }

        // Update progress.
        double remaining = Math.max(0.0, totalDistanceMeters - distanceTraveledMeters);
        double fraction = totalDistanceMeters > 0
                ? Math.min(1.0, distanceTraveledMeters / totalDistanceMeters)
                : 0.0;

        OnNavigationUpdateListener l = listener;
        if (l != null) {
            l.onProgressUpdate(remaining, fraction);
        }
    }

    /**
     * Stops navigation and discards all ephemeral state.
     */
    public void stop() {
        isNavigating = false;
        this.listener = null;
        this.lastLocation = null;
        this.distanceTraveledMeters = 0.0;
        this.currentStepIndex = 0;
        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Navigation stopped — ephemeral state discarded");
        }
    }

    // ----- Accessors -----

    @NonNull
    public List<DirectionStep> getSteps() {
        return steps;
    }

    public int getCurrentStepIndex() {
        return currentStepIndex;
    }

    public double getTotalDistanceMeters() {
        return totalDistanceMeters;
    }

    public boolean isNavigating() {
        return isNavigating;
    }

    // ----- Utility -----

    /**
     * Haversine formula — computes the great-circle distance between two points.
     * No side effects; no data is retained.
     */
    private static double haversineDistance(double lat1, double lon1,
                                            double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_M * c;
    }
}
