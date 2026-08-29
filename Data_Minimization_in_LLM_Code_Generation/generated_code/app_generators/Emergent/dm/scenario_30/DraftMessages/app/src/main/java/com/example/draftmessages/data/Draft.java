package com.example.draftmessages.data;

/**
 * In-memory representation of a single draft.
 * The {@code content} field holds decrypted plaintext and only exists while the
 * draft is actively being displayed or edited.
 */
public final class Draft {

    public static final long NO_ID = -1L;

    private final long id;
    private final String content;
    private final long createdAt;
    private final long updatedAt;

    public Draft(long id, String content, long createdAt, long updatedAt) {
        this.id = id;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public boolean isNew() {
        return id == NO_ID;
    }
}
