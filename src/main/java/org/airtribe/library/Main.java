package org.airtribe.library;

import java.time.Clock;
import java.util.Set;
import org.airtribe.library.exception.LibraryException;
import org.airtribe.library.model.*;
import org.airtribe.library.search.SearchType;

/** Scripted walkthrough of every feature. */
public class Main {
    public static void main(String[] args) {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%4$-7s %5$s%6$s%n");
        Library library = new Library(Clock.systemDefaultZone());
        var inventory = library.inventory();

        inventory.addBranch(new Branch("CEN", "Central"));
        inventory.addBranch(new Branch("EAST", "East"));
        inventory.addBook(new Book("9780134685991", "Effective Java", "Joshua Bloch", 2018, "Programming"));
        inventory.addBook(new Book("9780132350884", "Clean Code", "Robert C. Martin", 2008, "Programming"));
        inventory.addBook(new Book("9780441013593", "Dune", "Frank Herbert", 1965, "Science Fiction"));
        BookCopy java = inventory.addCopy("9780134685991", "CEN");
        inventory.addCopy("9780132350884", "CEN");
        BookCopy dune = inventory.addCopy("9780441013593", "CEN");

        library.patrons().add("P1", "Asha", "asha@example.com", Set.of("Programming"));
        library.patrons().add("P2", "Ravi", "ravi@example.com", Set.of());

        System.out.println("Search 'java': " + inventory.search(SearchType.TITLE, "java"));

        library.lending().checkout("P1", "9780134685991", "CEN");
        library.lending().reserve("P2", "9780134685991", "CEN");
        library.lending().returnCopy(java.id());          // notifies P2
        library.lending().checkout("P2", "9780134685991", "CEN");

        inventory.dispatchTransfer(dune.id(), "EAST");
        inventory.receiveTransfer(dune.id());

        System.out.println("History P1: " + library.lending().history("P1").size() + " loan(s)");
        System.out.println("Borrowed at CEN: " + inventory.copiesAt("CEN", CopyStatus.BORROWED).size());
        System.out.println("Recommended for P1: " + library.recommendations().recommend("P1", 2));

        try {
            library.lending().checkout("P1", "9780441013593", "CEN");
        } catch (LibraryException e) {
            System.out.println("Handled: " + e.getMessage());
        }
    }
}
