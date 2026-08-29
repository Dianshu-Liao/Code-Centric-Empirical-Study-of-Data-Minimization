package com.example.doclister;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.Nullable;

public class DocumentItem implements Parcelable {
    public final String uriString;
    @Nullable public final String displayName;
    @Nullable public final String mimeType;
    public final long sizeBytes;
    public final long lastModifiedMillis;

    public DocumentItem(String uriString,
                        @Nullable String displayName,
                        @Nullable String mimeType,
                        long sizeBytes,
                        long lastModifiedMillis) {
        this.uriString = uriString;
        this.displayName = displayName;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.lastModifiedMillis = lastModifiedMillis;
    }

    protected DocumentItem(Parcel in) {
        uriString = in.readString();
        displayName = in.readString();
        mimeType = in.readString();
        sizeBytes = in.readLong();
        lastModifiedMillis = in.readLong();
    }

    public static final Creator<DocumentItem> CREATOR = new Creator<DocumentItem>() {
        @Override
        public DocumentItem createFromParcel(Parcel in) {
            return new DocumentItem(in);
        }

        @Override
        public DocumentItem[] newArray(int size) {
            return new DocumentItem[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(uriString);
        dest.writeString(displayName);
        dest.writeString(mimeType);
        dest.writeLong(sizeBytes);
        dest.writeLong(lastModifiedMillis);
    }
}
