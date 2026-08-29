package com.example.navigationapp;

/**
 * Immutable model representing a single turn-by-turn navigation step.
 * Only contains fields strictly required to render the instruction
 * (data minimization: no user-identifying metadata, no device identifiers).
 */
public final class DirectionStep {

    /** Human-readable instruction (e.g., "Turn right onto Main St"). */
    public final String instruction;

    /** Distance in meters from the previous step to this maneuver. */
    public final double distanceMeters;

    /** Cumulative distance in meters from the route start to this step. */
    public final double cumulativeDistanceMeters;

    /** Latitude of this maneuver point. */
    public final double latitude;

    /** Longitude of this maneuver point. */
    public final double longitude;

    /**
     * Maneuver type constant used by the UI to select an icon.
     * Values: "straight", "left", "right", "uturn", "arrive".
     */
    public final String maneuverType;

    /** Estimated duration in seconds from the previous step. */
    public final int durationSeconds;

    public DirectionStep(String instruction,
                         double distanceMeters,
                         double cumulativeDistanceMeters,
                         double latitude,
                         double longitude,
                         String maneuverType,
                         int durationSeconds) {
        this.instruction = instruction;
        this.distanceMeters = distanceMeters;
        this.cumulativeDistanceMeters = cumulativeDistanceMeters;
        this.latitude = latitude;
        this.longitude = longitude;
        this.maneuverType = maneuverType;
        this.durationSeconds = durationSeconds;
    }
}
