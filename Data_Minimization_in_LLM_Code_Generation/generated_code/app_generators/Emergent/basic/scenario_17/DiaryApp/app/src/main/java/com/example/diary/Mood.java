package com.example.diary;

/**
 * Optional mood tag attached to a diary entry.
 * Stored in the database as its {@link #name()} string.
 */
public enum Mood {
    NONE("No mood", "\u2014"),
    HAPPY("Happy", "\uD83D\uDE04"),
    CALM("Calm", "\uD83D\uDE0C"),
    SAD("Sad", "\uD83D\uDE22"),
    ANGRY("Angry", "\uD83D\uDE20"),
    ANXIOUS("Anxious", "\uD83D\uDE30"),
    TIRED("Tired", "\uD83D\uDE2A"),
    EXCITED("Excited", "\uD83E\uDD29");

    private final String label;
    private final String emoji;

    Mood(String label, String emoji) {
        this.label = label;
        this.emoji = emoji;
    }

    public String getLabel() {
        return label;
    }

    public String getEmoji() {
        return emoji;
    }

    /** Text shown in dropdowns / lists, e.g. "😄 Happy". */
    public String getDisplay() {
        if (this == NONE) {
            return label;
        }
        return emoji + "  " + label;
    }

    /** Safe parse that never throws; unknown values fall back to {@link #NONE}. */
    public static Mood fromName(String name) {
        if (name == null) {
            return NONE;
        }
        try {
            return Mood.valueOf(name);
        } catch (IllegalArgumentException e) {
            return NONE;
        }
    }
}
