package com.example.searchhistorycache;

import android.provider.BaseColumns;

final class SearchHistoryContract {
    private SearchHistoryContract() {}

    static final class History implements BaseColumns {
        private History() {}

        static final String TABLE = "history";
        static final String COL_QUERY = "query";
        static final String COL_LAST_USED_AT = "last_used_at";
    }
}
