package com.example.searchhistory;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SearchItem {
    private final long id;
    private final String query;
    private final long timestamp;

    public SearchItem(long id, String query, long timestamp) {
        this.id = id;
        this.query = query;
        this.timestamp = timestamp;
    }

    public long getId() {
        return id;
    }

    public String getQuery() {
        return query;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getFormattedTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
