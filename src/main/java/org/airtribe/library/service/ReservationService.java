package org.airtribe.library.service;

import java.time.*;
import java.util.*;
import java.util.logging.*;
import org.airtribe.library.model.*;
import org.airtribe.library.notification.NotificationListener;
import org.airtribe.library.repository.Repository;

/**
 * First-come, first-served holds per title and pickup branch.
 * Invariant: no copy stays AVAILABLE while someone is WAITING for that title at that branch.
 */
public class ReservationService implements CopyAvailabilityListener {
    private static final Logger LOG = Logger.getLogger(ReservationService.class.getName());
    static final int HOLD_DAYS = 3;

    private final Repository<Reservation> reservations;
    private final InventoryService inventory;
    private final PatronService patrons;
    private final Clock clock;
    private final List<NotificationListener> listeners = new ArrayList<>();
    private int sequence;

    public ReservationService(Repository<Reservation> reservations, InventoryService inventory,
                              PatronService patrons, Clock clock) {
        this.reservations = reservations;
        this.inventory = inventory;
        this.patrons = patrons;
        this.clock = clock;
    }

    public void addListener(NotificationListener listener) { listeners.add(listener); }

    Reservation reserve(String patronId, String isbn, String branchId) {
        patrons.get(patronId);
        String key = inventory.getBook(isbn).isbn();
        inventory.getBranch(branchId);
        List<BookCopy> atBranch = inventory.copiesOf(key).stream()
                .filter(c -> c.branchId().equals(branchId)).toList();
        if (atBranch.isEmpty()) {
            throw Rules.reject(LOG, "Branch " + branchId + " has no copy of " + key);
        }
        if (atBranch.stream().anyMatch(c -> c.status() == CopyStatus.AVAILABLE)) {
            throw Rules.reject(LOG, "A copy is on the shelf; check it out instead: " + key);
        }
        if (activeFor(patronId, key).isPresent()) {
            throw Rules.reject(LOG, "Patron " + patronId + " already reserved " + key);
        }
        Reservation reservation = new Reservation("R" + (++sequence), patronId, key, branchId);
        reservations.save(reservation);
        LOG.info(() -> "Reservation " + reservation.id() + " created for " + patronId);
        return reservation;
    }

    public void cancel(String reservationId) {
        Reservation reservation = Rules.require(reservations, "Reservation", reservationId, LOG);
        if (!reservation.isActive()) {
            throw Rules.reject(LOG, "Reservation is already closed: " + reservationId);
        }
        close(reservation, ReservationStatus.CANCELLED);
    }

    /** Releases uncollected holds and offers each copy to the next patron. Run daily. */
    public void expireHolds() {
        LocalDate today = LocalDate.now(clock);
        reservations.findAll().stream()
                .filter(r -> r.status() == ReservationStatus.READY && today.isAfter(r.holdUntil()))
                .forEach(r -> close(r, ReservationStatus.EXPIRED));
    }

    Optional<Reservation> activeFor(String patronId, String isbn) {
        return reservations.findAll().stream()
                .filter(r -> r.isActive() && r.patronId().equals(patronId) && r.isbn().equals(isbn))
                .findFirst();
    }

    void close(Reservation reservation, ReservationStatus outcome) {
        boolean wasHolding = reservation.status() == ReservationStatus.READY
                && outcome != ReservationStatus.FULFILLED;
        reservation.close(outcome);
        LOG.info(() -> "Reservation " + reservation.id() + " " + outcome);
        if (wasHolding) {
            release(reservation.heldCopyId());
        }
    }

    void release(String copyId) {
        BookCopy copy = inventory.getCopy(copyId);
        copy.releaseHold();
        inventory.publishAvailable(copy);
    }

    @Override
    public void onCopyAvailable(BookCopy copy) {
        if (copy.status() != CopyStatus.AVAILABLE) {
            return;
        }
        reservations.findAll().stream()
                .filter(r -> r.status() == ReservationStatus.WAITING && r.isbn().equals(copy.isbn())
                        && r.pickupBranchId().equals(copy.branchId()))
                .findFirst()
                .ifPresent(r -> {
                    copy.hold();
                    r.markReady(copy.id(), LocalDate.now(clock).plusDays(HOLD_DAYS));
                    notifyReady(r);
                });
    }

    private void notifyReady(Reservation r) {
        for (NotificationListener listener : listeners) {
            try {
                listener.onBookReady(patrons.get(r.patronId()), inventory.getBook(r.isbn()),
                        inventory.getBranch(r.pickupBranchId()), r.holdUntil());
            } catch (RuntimeException e) {
                // A broken channel must not fail the return that triggered it.
                LOG.log(Level.SEVERE, "Notification failed for reservation " + r.id(), e);
            }
        }
    }
}
