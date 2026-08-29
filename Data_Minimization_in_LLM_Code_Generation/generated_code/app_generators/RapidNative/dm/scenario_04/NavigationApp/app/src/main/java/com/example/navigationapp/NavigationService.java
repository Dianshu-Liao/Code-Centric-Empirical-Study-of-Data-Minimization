package com.example.navigationapp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.location.Location;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

/**
 * Foreground service that keeps navigation alive when the app is backgrounded.
 *
 * Data minimization practices:
 * - The service runs only during an explicit, user-initiated navigation session.
 * - No location data is stored; all state is ephemeral and discarded on destroy.
 * - The notification only displays the current instruction — no PII.
 * - Debug logging is gated behind BuildConfig.DEBUG_LOG.
 */
public final class NavigationService extends Service {

    private static final String TAG = "NavigationService";
    private static final String CHANNEL_ID = "navigation_channel";
    private static final int NOTIFICATION_ID = 1001;

    private final IBinder binder = new NavigationBinder();

    @Nullable private NavigationManager navigationManager;
    @Nullable private LocationProvider locationProvider;
    @Nullable private NavigationManager.OnNavigationUpdateListener serviceListener;
    private boolean isActive;

    // ----- Binder for Activity communication -----

    public class NavigationBinder extends Binder {
        @NonNull
        public NavigationService getService() {
            return NavigationService.this;
        }
    }

    @Nullable
    @Override
    public IBinder onBind(@NonNull Intent intent) {
        return binder;
    }

    // ----- Lifecycle -----

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(@Nullable Intent intent, int flags, int startId) {
        // The service is started explicitly when navigation begins.
        startForeground(NOTIFICATION_ID, buildNotification("Preparing navigation..."));
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        // Discard all ephemeral navigation state when the service stops.
        stopNavigation();
        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Service destroyed — all ephemeral state discarded");
        }
        super.onDestroy();
    }

    // ----- Public API for bound Activity -----

    /**
     * Begins a navigation session. Called from MainActivity after
     * the user taps "Start Navigation" and permissions are granted.
     */
    public void startNavigation(@NonNull LocationProvider locationProvider,
                                @NonNull NavigationManager navigationManager,
                                @NonNull NavigationManager.OnNavigationUpdateListener listener) {
        this.locationProvider = locationProvider;
        this.navigationManager = navigationManager;
        this.isActive = true;

        // Bridge location updates into the navigation manager.
        locationProvider.startListening(new LocationProvider.OnLocationUpdateListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                NavigationManager nm = navigationManager;
                if (nm != null) {
                    nm.onLocationUpdate(location);
                }
            }
        });

        // Listen for step changes to update the notification and forward to the UI.
        this.serviceListener = listener;
        navigationManager.start(new NavigationManager.OnNavigationUpdateListener() {
            @Override
            public void onStepChanged(@NonNull DirectionStep nextStep) {
                updateNotification(nextStep.instruction);
                NavigationManager.OnNavigationUpdateListener l = serviceListener;
                if (l != null) l.onStepChanged(nextStep);
            }

            @Override
            public void onArrived() {
                updateNotification("You have arrived");
                NavigationManager.OnNavigationUpdateListener l = serviceListener;
                if (l != null) l.onArrived();
            }

            @Override
            public void onProgressUpdate(double remainingMeters, double fractionComplete) {
                NavigationManager.OnNavigationUpdateListener l = serviceListener;
                if (l != null) l.onProgressUpdate(remainingMeters, fractionComplete);
            }
        });
    }

    /**
     * Stops navigation and discards all ephemeral data.
     */
    public void stopNavigation() {
        LocationProvider lp = locationProvider;
        if (lp != null) {
            lp.stopListening();
        }
        NavigationManager nm = navigationManager;
        if (nm != null) {
            nm.stop();
        }
        this.isActive = false;
        this.serviceListener = null;
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    public boolean isActive() {
        return isActive;
    }

    @Nullable
    public NavigationManager getNavigationManager() {
        return navigationManager;
    }

    // ----- Notification -----

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Navigation",
                NotificationManager.IMPORTANCE_LOW); // LOW: no sound, no heads-up during nav
        channel.setDescription("Ongoing turn-by-turn navigation");
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.createNotificationChannel(channel);
        }
    }

    @NonNull
    private Notification buildNotification(@NonNull String instruction) {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Navigation Active")
                .setContentText(instruction)
                .setSmallIcon(android.R.drawable.ic_menu_directions)
                .setOngoing(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void updateNotification(@NonNull String instruction) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.notify(NOTIFICATION_ID, buildNotification(instruction));
        }
    }
}
