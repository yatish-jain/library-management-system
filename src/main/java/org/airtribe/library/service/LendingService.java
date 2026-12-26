package org.airtribe.library.service;

import java.time.*;
import java.util.*;
import java.util.logging.Logger;
import org.airtribe.library.model.*;
import org.airtribe.library.repository.Repository;

public class LendingService {
    private static final Logger LOG = Logger.getLogger(LendingService.class.getName());
    static final int LOAN_DAYS = 14;
    static final int MAX_ACTIVE_LOANS = 5;

    private final Repository<Loan> loans;
    private final InventoryService inventory;
    private final PatronService patrons;
    private final ReservationService reservations;
    private final Clock clock;
    private int sequence;

    public LendingService(Repository<Loan> loans, InventoryService inventory, PatronService patrons,
                          ReservationService reservations, Clock clock) {
        this.loans = loans;
        this.inventory = inventory;
        this.patrons = patrons;
        this.reservations = reservations;
        this.clock = clock;
    }

    public Loan checkout(String patronId, String isbn, String branchId) {
        reservations.expireHolds();
        patrons.get(patronId);
        String key = inventory.getBook(isbn).isbn();
        inventory.getBranch(branchId);
        List<Loan> active = history(patronId).stream().filter(Loan::isActive).toList();
        if (active.size() >= MAX_ACTIVE_LOANS) {
            throw Rules.reject(LOG, "Loan limit reached for patron " + patronId);
        }
        if (active.stream().anyMatch(l -> l.isbn().equals(key))) {
            throw Rules.reject(LOG, "Patron " + patronId + " already has " + key);
        }
        Optional<Reservation> reservation = reservations.activeFor(patronId, key);
        BookCopy copy = reservation
                .filter(r -> r.status() == ReservationStatus.READY && r.pickupBranchId().equals(branchId))
                .map(r -> inventory.getCopy(r.heldCopyId()))
                .orElseGet(() -> inventory.copiesAt(branchId, CopyStatus.AVAILABLE).stream()
                        .filter(c -> c.isbn().equals(key))
                        .findFirst()
                        .orElseThrow(() -> Rules.reject(LOG, "No available copy of " + key + " at " + branchId)));
        copy.lend();

        // Borrowing satisfies the reservation; free any different copy that was held for it.
        reservation.ifPresent(r -> {
            String otherHeld = r.status() == ReservationStatus.READY && !copy.id().equals(r.heldCopyId())
                    ? r.heldCopyId() : null;
            reservations.close(r, ReservationStatus.FULFILLED);
            if (otherHeld != null) {
                reservations.release(otherHeld);
            }
        });

        LocalDate today = LocalDate.now(clock);
        Loan loan = new Loan("L" + (++sequence), patronId, copy.id(), key, today, today.plusDays(LOAN_DAYS));
        loans.save(loan);
        LOG.info(() -> "Checkout " + loan.id() + ": " + copy.id() + " to " + patronId + ", due " + loan.dueOn());
        return loan;
    }

    /** Placed here because the rule "not already borrowing it" needs loan data. */
    public Reservation reserve(String patronId, String isbn, String branchId) {
        reservations.expireHolds();
        String key = inventory.getBook(isbn).isbn();
        if (history(patronId).stream().anyMatch(l -> l.isActive() && l.isbn().equals(key))) {
            throw Rules.reject(LOG, "Patron " + patronId + " is already borrowing " + key);
        }
        return reservations.reserve(patronId, key, branchId);
    }

    /** Copies are returned to their owning branch. */
    public Loan returnCopy(String copyId) {
        BookCopy copy = inventory.getCopy(copyId);
        Loan loan = loans.findAll().stream()
                .filter(l -> l.isActive() && l.copyId().equals(copyId))
                .findFirst()
                .orElseThrow(() -> Rules.reject(LOG, "Copy is not on loan: " + copyId));
        LocalDate today = LocalDate.now(clock);
        loan.close(today);
        copy.giveBack();
        LOG.info(() -> "Return " + loan.id() + (loan.isOverdue(today) ? " (OVERDUE)" : ""));
        inventory.publishAvailable(copy);
        return loan;
    }

    public List<Loan> history(String patronId) {
        patrons.get(patronId);
        return loans.findAll().stream().filter(l -> l.patronId().equals(patronId)).toList();
    }

    public List<Loan> allLoans() { return loans.findAll(); }
}
