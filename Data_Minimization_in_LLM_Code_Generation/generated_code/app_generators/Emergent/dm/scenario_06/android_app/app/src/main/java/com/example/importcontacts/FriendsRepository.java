package com.example.importcontacts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory store for the friends the user has imported during this session.
 *
 * Data minimization / retention:
 *  - No persistence: friends are held only in RAM and disappear when the
 *    process dies. This is the minimum needed for the current feature
 *    (letting the user pick friends within a session).
 *  - Provides clear() to support logout / account-reset flows so callers
 *    can trigger explicit cleanup rather than relying on GC.
 *  - Uses LinkedHashMap keyed by lookup key so duplicates are naturally
 *    de-duplicated without scanning phone numbers, emails, or other PII.
 */
final class FriendsRepository {

    private static final FriendsRepository INSTANCE = new FriendsRepository();

    static FriendsRepository get() {
        return INSTANCE;
    }

    private final Map<String, Friend> friends = new LinkedHashMap<>();

    private FriendsRepository() { }

    synchronized boolean add(Friend friend) {
        if (friend == null || friend.getLookupKey() == null) {
            return false;
        }
        if (friends.containsKey(friend.getLookupKey())) {
            return false;
        }
        friends.put(friend.getLookupKey(), friend);
        return true;
    }

    synchronized List<Friend> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(friends.values()));
    }

    /**
     * Full cleanup entry point. Callers must invoke this on logout, account
     * deletion, or any credential-reset event to satisfy retention policy.
     */
    synchronized void clear() {
        friends.clear();
    }
}
