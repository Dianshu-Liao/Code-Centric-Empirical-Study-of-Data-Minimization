package com.financedashboard.ui;

import android.app.Application;
import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.financedashboard.FinanceDashboardApp;
import com.financedashboard.data.FinanceContract;
import com.financedashboard.data.FinanceDatabaseHelper;
import com.financedashboard.model.Account;
import com.financedashboard.model.Session;
import com.financedashboard.util.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * ViewModel for the dashboard screen.
 *
 * Compliance highlights:
 * - All database queries use EXPLICIT projections (no SELECT *).
 * - Row-level predicates applied (only active sessions, bounded result sets).
 * - Runs on a background executor to keep the UI thread free.
 */
public class DashboardViewModel extends AndroidViewModel {

    private final FinanceDatabaseHelper dbHelper;
    private final Executor executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<List<Account>> accounts = new MutableLiveData<>();
    private final MutableLiveData<String> sessionStatus = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        dbHelper = FinanceDashboardApp.getInstance().getDatabaseHelper();
    }

    public LiveData<List<Account>> getAccounts() {
        return accounts;
    }

    public LiveData<String> getActiveSessionStatus() {
        return sessionStatus;
    }

    public LiveData<String> getError() {
        return error;
    }

    /**
     * Loads accounts using an explicit minimal projection.
     * Uses column whitelisting — never SELECT *.
     */
    public void loadAccounts() {
        executor.execute(() -> {
            try {
                List<Account> result = new ArrayList<>();
                Cursor cursor = dbHelper.getReadableDatabase().query(
                        FinanceContract.AccountEntry.TABLE_NAME,
                        FinanceContract.AccountEntry.MINIMAL_PROJECTION,
                        null, null, null, null,
                        FinanceContract.AccountEntry.COLUMN_ACCOUNT_NAME + " ASC",
                        "50"
                );

                while (cursor.moveToNext()) {
                    result.add(Account.fromCursor(cursor));
                }
                cursor.close();

                accounts.postValue(result);
            } catch (Exception e) {
                Logger.e(Logger.TAG, "Failed to load accounts", e);
                error.postValue("Failed to load accounts");
            }
        });
    }

    /**
     * Loads the active session status.
     * Uses explicit projection and row-level predicates (is_active = 1).
     */
    public void loadActiveSession() {
        executor.execute(() -> {
            try {
                Cursor cursor = dbHelper.getReadableDatabase().query(
                        FinanceContract.SessionEntry.TABLE_NAME,
                        FinanceContract.SessionEntry.MINIMAL_PROJECTION,
                        FinanceContract.SessionEntry.COLUMN_IS_ACTIVE + " = ?",
                        new String[]{"1"},
                        null, null,
                        FinanceContract.SessionEntry.COLUMN_EXPIRES_AT + " DESC",
                        "1"
                );

                if (cursor.moveToFirst()) {
                    Session s = Session.fromCursor(cursor);
                    sessionStatus.postValue(s.isExpired() ? "Expired" : "Active");
                } else {
                    sessionStatus.postValue("No session");
                }
                cursor.close();
            } catch (Exception e) {
                Logger.e(Logger.TAG, "Failed to load session", e);
                sessionStatus.postValue("Error");
            }
        });
    }

    /** Factory for creating the ViewModel with Application context. */
    public static class Factory implements ViewModelProvider.Factory {
        private final Application application;

        public Factory(Application application) {
            this.application = application;
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(DashboardViewModel.class)) {
                return (T) new DashboardViewModel(application);
            }
            throw new IllegalArgumentException("Unknown ViewModel class");
        }
    }
}
