package com.example.secureprofile.repository;

import android.content.Context;

import com.example.secureprofile.database.AppDatabase;
import com.example.secureprofile.database.UserProfile;
import com.example.secureprofile.database.UserProfileDao;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class UserProfileRepository {

    private final UserProfileDao userProfileDao;
    private final ExecutorService executorService;

    public UserProfileRepository(Context context) {
        AppDatabase db = AppDatabase.getDatabase(context);
        this.userProfileDao = db.userProfileDao();
        this.executorService = Executors.newSingleThreadExecutor();
    }

    public void getUserProfile(Consumer<UserProfile> callback) {
        executorService.execute(() -> {
            UserProfile userProfile = userProfileDao.getUserProfile();
            callback.accept(userProfile);
        });
    }

    public void saveUserProfile(UserProfile userProfile) {
        executorService.execute(() -> {
            // Clear old profile before inserting a new one to maintain a single profile
            userProfileDao.clear();
            userProfileDao.insert(userProfile);
        });
    }

    public void clearUserProfile() {
        executorService.execute(userProfileDao::clear);
    }
}
