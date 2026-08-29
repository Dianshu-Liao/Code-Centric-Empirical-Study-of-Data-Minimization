package com.example;

/**
 * Data class representing a navigation destination.
 * Designed with data minimization principles: minimal attributes stored,
 * no persistent device or user identifiers associated with the destination.
 */
public class Destination {
    private final String name;
    private final String address;
    private final double latitude;
    private final double longitude;
    private final boolean hasCoordinates;

    public Destination(String name, String address) {
        this.name = sanitizeInput(name);
        this.address = sanitizeInput(address);
        this.latitude = 0.0;
        this.longitude = 0.0;
        this.hasCoordinates = false;
    }

    public Destination(String name, double latitude, double longitude) {
        this.name = sanitizeInput(name);
        this.address = "";
        this.latitude = latitude;
        this.longitude = longitude;
        this.hasCoordinates = true;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public boolean hasCoordinates() {
        return hasCoordinates;
    }

    /**
     * Sanitizes raw user input to prevent injection attacks and strip unnecessary whitespace.
     */
    private String sanitizeInput(String input) {
        if (input == null) {
            return "";
        }
        return input.trim().replaceAll("[\\r\\n]", " ");
    }
}
