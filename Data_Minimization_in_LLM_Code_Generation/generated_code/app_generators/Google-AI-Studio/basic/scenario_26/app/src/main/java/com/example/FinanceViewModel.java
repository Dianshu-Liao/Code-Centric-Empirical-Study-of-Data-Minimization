package com.example;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

public class FinanceViewModel extends AndroidViewModel {

    private final FinanceRepository repository;
    private final LiveData<List<Account>> allAccounts;
    private final LiveData<SessionData> activeSession;
    private final LiveData<List<SessionData>> allSessions;

    public FinanceViewModel(@NonNull Application application) {
        super(application);
        repository = new FinanceRepository(application);
        allAccounts = repository.getAllAccounts();
        activeSession = repository.getActiveSession();
        allSessions = repository.getAllSessions();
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

    public void addAccount(String name, String type, double balance, String currency, String accountNumber) {
        Account account = new Account(name, type, balance, currency, accountNumber);
        repository.insertAccount(account);
    }

    public void updateAccount(Account account) {
        repository.updateAccount(account);
    }

    public void deleteAccount(Account account) {
        repository.deleteAccount(account);
    }

    public void createSession(String userId, String userRole) {
        long now = System.currentTimeMillis();
        String sessionId = "SESS_" + now;
        SessionData session = new SessionData(sessionId, userId, userRole, now, now, true);
        repository.createSession(session);
    }

    public void logout() {
        repository.endSession();
    }

    public void clearAllData() {
        repository.clearAllData();
    }
}
