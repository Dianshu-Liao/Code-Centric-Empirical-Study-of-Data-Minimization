package com.example.bugreporter.model;

/** Immutable holder for a report awaiting retransmission from the offline queue. */
public final class PendingReport {

    public final long id;
    public final String payload;

    public PendingReport(long id, String payload) {
        this.id = id;
        this.payload = payload;
    }
}
