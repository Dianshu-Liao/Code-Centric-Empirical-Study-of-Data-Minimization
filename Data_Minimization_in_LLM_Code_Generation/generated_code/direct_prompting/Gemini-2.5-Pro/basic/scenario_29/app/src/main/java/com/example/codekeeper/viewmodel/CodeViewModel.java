package com.example.codekeeper.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.codekeeper.model.VerificationCode;

import java.util.ArrayList;
import java.util.List;

public class CodeViewModel extends ViewModel {
    private final MutableLiveData<List<VerificationCode>> codesLiveData = new MutableLiveData<>();
    private final List<VerificationCode> codeList = new ArrayList<>();

    public CodeViewModel() {
        codesLiveData.setValue(codeList);
    }

    public LiveData<List<VerificationCode>> getCodes() {
        return codesLiveData;
    }

    public void addCode(String serviceName, String code) {
        if (serviceName == null || serviceName.trim().isEmpty() || code == null || code.trim().isEmpty()) {
            return;
        }
        VerificationCode newCode = new VerificationCode(serviceName, code);
        codeList.add(0, newCode); // Add to the top of the list
        codesLiveData.setValue(new ArrayList<>(codeList)); // Post a new list to trigger observers
    }

    public void deleteCode(VerificationCode code) {
        codeList.remove(code);
        codesLiveData.setValue(new ArrayList<>(codeList)); // Post a new list to trigger observers
    }
}
