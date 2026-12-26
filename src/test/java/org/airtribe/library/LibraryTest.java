package org.airtribe.library;

import java.time.*;
import java.util.*;
import java.util.logging.*;
import org.airtribe.library.exception.*;
import org.airtribe.library.model.*;
import org.airtribe.library.search.SearchType;

/** Dependency-free tests; exits non-zero on the first failure. */
public class LibraryTest {
    static final String JAVA = "9780134685991", CLEAN = "9780132350884", DUNE = "9780441013593";

    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    static final MutableClock CLOCK = new MutableClock();

    static Library fresh() {
        Library l = new Library(CLOCK);
        l.inventory().addBranch(new Branch("A", "Alpha"));
        l.inventory().addBranch(new Branch("B", "Beta"));
        l.inventory().addBook(new Book(JAVA, "Effective Java", "Joshua Bloch", 2018, "Programming"));
        l.inventory().addBook(new Book(CLEAN, "Clean Code", "Robert C. Martin", 2008, "Programming"));
        l.inventory().addBook(new Book(DUNE, "Dune", "Frank Herbert", 1965, "SciFi"));
        for (String id : List.of("P1", "P2", "P3")) {
            l.patrons().add(id, id, id + "@x.io", Set.of());
        }
        return l;
    }

    static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    static void rejects(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            check(type.isInstance(e), "wrong exception: " + e);
            return;
        }
        throw new AssertionError("expected " + type.getSimpleName());
    }

    public static void main(String[] args) {
        Logger.getLogger("").setLevel(Level.OFF);
        catalogue();
        lending();
        reservationQueueAndExpiry();
        borrowingElsewhereFreesHold();
        transfer();
        recommendations();
        System.out.println("All tests passed");
    }

    static void catalogue() {
        Library l = fresh();
        check(l.inventory().search(SearchType.AUTHOR, "bloch").size() == 1, "author search");
        check(l.inventory().search(SearchType.ISBN, "978-0134685991").size() == 1, "isbn search");
        l.inventory().updateBook(new Book(DUNE, "Dune (Deluxe)", "Frank Herbert", 1965, "SciFi"));
        check(l.inventory().search(SearchType.TITLE, "deluxe").size() == 1, "update");
        l.inventory().removeBook(DUNE);
        rejects(EntityNotFoundException.class, () -> l.inventory().getBook(DUNE));
        rejects(IllegalArgumentException.class, () -> new Book("12", "t", "a", 2000, "g"));
        l.patrons().update("P1", "New", "new@x.io", Set.of());
        check(l.patrons().get("P1").name().equals("New"), "patron update");
    }

    static void lending() {
        Library l = fresh();
        BookCopy copy = l.inventory().addCopy(JAVA, "A");
        l.lending().checkout("P1", JAVA, "A");
        rejects(BusinessRuleException.class, () -> l.lending().checkout("P2", JAVA, "A"));
        rejects(BusinessRuleException.class, () -> l.inventory().removeBook(JAVA));
        check(l.inventory().copiesAt("A", CopyStatus.BORROWED).size() == 1, "borrowed count");
        l.lending().returnCopy(copy.id());
        rejects(BusinessRuleException.class, () -> l.lending().returnCopy(copy.id()));
        check(l.lending().history("P1").size() == 1, "history kept");
    }

    static void reservationQueueAndExpiry() {
        Library l = fresh();
        List<String> notified = new ArrayList<>();
        l.reservations().addListener((p, b, br, until) -> notified.add(p.id()));
        BookCopy copy = l.inventory().addCopy(JAVA, "A");
        rejects(BusinessRuleException.class, () -> l.lending().reserve("P2", JAVA, "A"));
        l.lending().checkout("P1", JAVA, "A");
        rejects(BusinessRuleException.class, () -> l.lending().reserve("P1", JAVA, "A"));
        l.lending().reserve("P2", JAVA, "A");
        l.lending().reserve("P3", JAVA, "A");
        l.lending().returnCopy(copy.id());
        check(notified.equals(List.of("P2")) && copy.status() == CopyStatus.ON_HOLD, "FIFO hold");
        rejects(BusinessRuleException.class, () -> l.lending().checkout("P1", JAVA, "A"));
        CLOCK.now = CLOCK.now.plus(Duration.ofDays(4));
        l.reservations().expireHolds();
        check(notified.equals(List.of("P2", "P3")), "next patron after expiry");
        l.lending().checkout("P3", JAVA, "A");
        check(copy.status() == CopyStatus.BORROWED, "collected");
    }

    static void borrowingElsewhereFreesHold() {
        Library l = fresh();
        BookCopy a = l.inventory().addCopy(JAVA, "A");
        l.inventory().addCopy(JAVA, "B");
        l.lending().checkout("P1", JAVA, "A");
        l.lending().reserve("P2", JAVA, "A");
        l.lending().returnCopy(a.id());
        l.lending().checkout("P2", JAVA, "B");
        check(a.status() == CopyStatus.AVAILABLE, "unused hold released");
    }

    static void transfer() {
        Library l = fresh();
        BookCopy copy = l.inventory().addCopy(DUNE, "A");
        l.inventory().dispatchTransfer(copy.id(), "B");
        rejects(BusinessRuleException.class, () -> l.lending().checkout("P1", DUNE, "B"));
        l.lending().reserve("P1", DUNE, "B");
        l.inventory().receiveTransfer(copy.id());
        check(copy.status() == CopyStatus.ON_HOLD && copy.branchId().equals("B"), "held on arrival");
    }

    static void recommendations() {
        Library l = fresh();
        for (String isbn : List.of(JAVA, CLEAN, DUNE)) l.inventory().addCopy(isbn, "A");
        BookCopy java2 = l.inventory().addCopy(JAVA, "A");
        l.lending().checkout("P2", JAVA, "A");
        l.lending().checkout("P2", DUNE, "A");
        l.lending().checkout("P1", JAVA, "A");
        List<Book> result = l.recommendations().recommend("P1", 5);
        check(result.stream().noneMatch(b -> b.isbn().equals(JAVA)), "excludes read " + java2.id());
        check(result.size() == 2 && result.get(0).isbn().equals(DUNE), "collaborative ranks first: " + result);
        check(!l.recommendations().recommend("P3", 1).isEmpty(), "cold start");
    }
}
