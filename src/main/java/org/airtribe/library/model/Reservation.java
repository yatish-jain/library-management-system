package org.airtribe.library.model;

import java.time.LocalDate;

/** WAITING -> READY (a copy is held) -> FULFILLED, CANCELLED or EXPIRED. */
public class Reservation {
    private final String id;
    private final String patronId;
    private final String isbn;
    private final String pickupBranchId;
    private ReservationStatus status = ReservationStatus.WAITING;
    private String heldCopyId;
    private LocalDate holdUntil;

    public Reservation(String id, String patronId, String isbn, String pickupBranchId) {
        this.id = id;
        this.patronId = patronId;
        this.isbn = isbn;
        this.pickupBranchId = pickupBranchId;
    }

    public String id() { return id; }
    public String patronId() { return patronId; }
    public String isbn() { return isbn; }
    public String pickupBranchId() { return pickupBranchId; }
    public ReservationStatus status() { return status; }
    public String heldCopyId() { return heldCopyId; }
    public LocalDate holdUntil() { return holdUntil; }
    public boolean isActive() {
        return status == ReservationStatus.WAITING || status == ReservationStatus.READY;
    }

    public void markReady(String copyId, LocalDate until) {
        status = ReservationStatus.READY;
        heldCopyId = copyId;
        holdUntil = until;
    }

    /** Moves to a terminal state. */
    public void close(ReservationStatus terminal) { status = terminal; }
}
