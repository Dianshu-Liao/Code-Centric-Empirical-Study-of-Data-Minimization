package com.example.fileimporter;

import android.content.Context;
import android.util.Log;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class UiLogger {

    private static final String TAG = "FileImporter";
    private static final SimpleDateFormat TS = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private UiLogger() {}

    public static void i(@NonNull Context context,
                         @NonNull TextView logView,
                         @NonNull ScrollView scrollView,
                         @NonNull String message) {
        append(logView, scrollView, "I", message);
        // Data minimization: suppress logs in release builds.
        if (BuildConfig.DEBUG) {
            Log.i(TAG, message);
        }
    }

    public static void e(@NonNull Context context,
                         @NonNull TextView logView,
                         @NonNull ScrollView scrollView,
                         @NonNull String message,
                         @NonNull Throwable t) {
        append(logView, scrollView, "E", message + " (" + t.getClass().getSimpleName() + ")");
        // Data minimization: suppress logs in release builds; avoid printing stack traces in production.
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, t);
        }
    }

    private static void append(@NonNull final TextView logView,
                               @NonNull final ScrollView scrollView,
                               @NonNull String level,
                               @NonNull String message) {
        String line = TS.format(new Date()) + " " + level + " " + message + "\n";
        logView.append(line);
        scrollView.post(new Runnable() {
            @Override
            public void run() {
                scrollView.fullScroll(ScrollView.FOCUS_DOWN);
            }
        });
    }
}
