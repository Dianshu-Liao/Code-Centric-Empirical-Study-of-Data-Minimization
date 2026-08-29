package com.diary.app.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Utilities for mood tag handling.
 * Moods are optional user-selected tags stored alongside diary entries.
 */
public final class MoodUtils {

    public static final String MOOD_HAPPY    = "happy";
    public static final String MOOD_NEUTRAL  = "neutral";
    public static final String MOOD_SAD      = "sad";
    public static final String MOOD_ANXIOUS  = "anxious";
    public static final String MOOD_ANGRY    = "angry";
    public static final String MOOD_EXCITED  = "excited";
    public static final String MOOD_TIRED    = "tired";
    public static final String MOOD_GRATEFUL = "grateful";

    public static final List<String> ALL_MOODS = Collections.unmodifiableList(Arrays.asList(
            MOOD_HAPPY, MOOD_NEUTRAL, MOOD_SAD, MOOD_ANXIOUS,
            MOOD_ANGRY, MOOD_EXCITED, MOOD_TIRED, MOOD_GRATEFUL
    ));

    /**
     * Returns the emoji representation for a given mood tag.
     */
    @NonNull
    public static String getEmoji(@Nullable String mood) {
        if (mood == null) return "";
        switch (mood) {
            case MOOD_HAPPY:    return "\uD83D\uDE0A"; // 😊
            case MOOD_NEUTRAL:  return "\uD83D\uDE10"; // 😐
            case MOOD_SAD:      return "\uD83D\uDE22"; // 😢
            case MOOD_ANXIOUS:  return "\uD83D\uDE30"; // 😰
            case MOOD_ANGRY:    return "\uD83D\uDE20"; // 😠
            case MOOD_EXCITED:  return "\uD83E\uDD29"; // 🤩
            case MOOD_TIRED:    return "\uD83D\uDE34"; // 😴
            case MOOD_GRATEFUL: return "\uD83D\uDE4F"; // 🙏
            default:            return "";
        }
    }

    /**
     * Returns a human-readable label for a mood tag.
     */
    @NonNull
    public static String getLabel(@Nullable String mood) {
        if (mood == null) return "";
        switch (mood) {
            case MOOD_HAPPY:    return "Happy";
            case MOOD_NEUTRAL:  return "Neutral";
            case MOOD_SAD:      return "Sad";
            case MOOD_ANXIOUS:  return "Anxious";
            case MOOD_ANGRY:    return "Angry";
            case MOOD_EXCITED:  return "Excited";
            case MOOD_TIRED:    return "Tired";
            case MOOD_GRATEFUL: return "Grateful";
            default:            return mood;
        }
    }

    /**
     * Validates that a mood string is a known tag.
     * Returns null if invalid (treats as "no mood selected").
     */
    @Nullable
    public static String validate(@Nullable String mood) {
        if (mood == null) return null;
        return ALL_MOODS.contains(mood) ? mood : null;
    }

    private MoodUtils() {}
}
