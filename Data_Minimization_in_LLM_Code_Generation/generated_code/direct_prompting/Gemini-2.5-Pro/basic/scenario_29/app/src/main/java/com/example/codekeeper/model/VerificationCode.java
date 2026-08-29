package com.example.codekeeper.model;

import java.util.Objects;
import java.util.UUID;

public class VerificationCode {
    private final String id;
    private final String serviceName;
    private final String code;

    public VerificationCode(String serviceName, String code) {
        this.id = UUID.randomUUID().toString();
        this.serviceName = serviceName;
        this.code = code;
    }

    public String getId() {
        return id;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getCode() {
        return code;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VerificationCode that = (VerificationCode) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
