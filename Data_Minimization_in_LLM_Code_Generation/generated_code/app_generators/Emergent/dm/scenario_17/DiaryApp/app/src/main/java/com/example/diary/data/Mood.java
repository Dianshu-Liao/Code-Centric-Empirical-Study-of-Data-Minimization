package com.example.diary.data;

import androidx.annotation.NonNull;

/**
 * Optional mood tag for a diary entry.
 *
 * Stored as a short, stable, non-identifying string token. It carries no PII and
 * is not usable for tracking.
 */
public enum Mood {
    NONE("none", "—"),
    HAPPY("happy", "Happy"),
    CALM("calm", "Calm"),
    GRATEFUL("grateful", "Grateful"),
    SAD("sad", "Sad"),
    ANXIOUS("anxious", "Anxious"),
    ANGRY("angry", "Angry");

    private final String token;
    private final String label;

    Mood(String token, String label) {
        this.token = token;
        this.label = label;
    }

    public String token() {
        return token;
    }

    public String label() {
        return label;
    }

    @NonNull
    public static Mood fromToken(String token) {
        if (token != null) {
            for (Mood m : values()) {
                if (m.token.equals(token)) {
                    return m;
                }
            }
        }
        return NONE;
    }
}
