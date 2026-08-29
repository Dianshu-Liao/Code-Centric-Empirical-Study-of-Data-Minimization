package com.example;

import android.net.Uri;

public class Contact {
    private String id;
    private String name;
    private String phoneNumber;
    private Uri photoUri;
    private boolean isSelected;

    public Contact(String id, String name, String phoneNumber, Uri photoUri) {
        this.id = id;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.photoUri = photoUri;
        this.isSelected = false;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public Uri getPhotoUri() {
        return photoUri;
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
    }
}
