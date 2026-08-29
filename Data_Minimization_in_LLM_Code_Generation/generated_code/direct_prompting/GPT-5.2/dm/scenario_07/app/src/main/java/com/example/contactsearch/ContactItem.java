package com.example.contactsearch;

import androidx.annotation.NonNull;

public final class ContactItem {
    @NonNull public final String name;
    @NonNull public final String phone;

    public ContactItem(@NonNull String name, @NonNull String phone) {
        this.name = name;
        this.phone = phone;
    }
}
