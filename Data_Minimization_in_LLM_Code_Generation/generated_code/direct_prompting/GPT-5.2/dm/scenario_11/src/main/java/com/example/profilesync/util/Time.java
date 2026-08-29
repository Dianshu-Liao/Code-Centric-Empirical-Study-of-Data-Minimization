package com.example.profilesync.util;

public final class Time {
    private Time() {}
    public static long nowMs() {
        return System.currentTimeMillis();
    }
}
