package com.example;

import android.app.Application;

import androidx.lifecycle.LiveData;

import java.util.List;

public class FinanceRepository {

    private final AccountDao accountDao;
    private final SessionDao sessionDao;
    private final LiveData<List<Account>> allAccounts;
    private final LiveData<SessionData> activeSession;
    private final LiveData<List<SessionData>> allSessions;

    public FinanceRepository(Application application) {
        FinanceDatabase db = FinanceDatabase.getDatabase(application);
        accountDao = db.accountDao();
        sessionDao = db.sessionDao();
        allAccounts = accountDao.getAllAccounts();
        activeSession = sessionDao.getActiveSession();
        allSessions = sessionDao.getAllSessions();
    }

    public LiveData<List<Account>> getAllAccounts() {
        return allAccounts;
    }

    public LiveData<SessionData> getActiveSession() {
        return activeSession;
    }

    public LiveData<List<SessionData>> getAllSessions() {
        return allSessions;
    }

    public void insertAccount(Account account) {
        FinanceDatabase.databaseWriteExecutor.execute(() -> {
            accountDao.insertAccount(account);
        });
    }

    public void updateAccount(Account account) {
        FinanceDatabase.databaseWriteExecutor.execute(() -> {
            accountDao.updateAccount(account);
        });
    }

    public void deleteAccount(Account account) {
        FinanceDatabase.databaseWriteExecutor.execute(() -> {
            accountDao.deleteAccount(account);
        });
    }

    public void createSession(SessionData sessionData) {
        FinanceDatabase.databaseWriteExecutor.execute(() -> {
            sessionDao.invalidateAllSessions();
            sessionDao.insertSession(sessionData);
        });
    }

    public void endSession() {
        FinanceDatabase.databaseWriteExecutor.execute(() -> {
            sessionDao.invalidateAllSessions();
        });
    }

    public void clearAllData() {
        FinanceDatabase.databaseWriteExecutor.execute(() -> {
            accountDao.deleteAllAccounts();
            sessionDao.deleteAllSessions();
        });
    }
}
