package org.airtribe.library.service;

import java.util.*;
import java.util.logging.Logger;
import org.airtribe.library.model.*;
import org.airtribe.library.repository.Repository;
import org.airtribe.library.search.*;

/** Catalogue, branches, physical copies and inter-branch transfers. */
public class InventoryService {
    private static final Logger LOG = Logger.getLogger(InventoryService.class.getName());
    private final Repository<Book> books;
    private final Repository<BookCopy> copies;
    private final Repository<Branch> branches;
    private final List<CopyAvailabilityListener> listeners = new ArrayList<>();
    private int copySequence;

    public InventoryService(Repository<Book> books, Repository<BookCopy> copies, Repository<Branch> branches) {
        this.books = books;
        this.copies = copies;
        this.branches = branches;
    }

    public void addListener(CopyAvailabilityListener listener) { listeners.add(listener); }

    public void publishAvailable(BookCopy copy) { listeners.forEach(l -> l.onCopyAvailable(copy)); }

    public void addBranch(Branch branch) {
        if (branches.findById(branch.id()).isPresent()) {
            throw Rules.reject(LOG, "Branch already exists: " + branch.id());
        }
        branches.save(branch);
        LOG.info(() -> "Added branch " + branch.id());
    }

    public void addBook(Book book) {
        if (books.findById(book.isbn()).isPresent()) {
            throw Rules.reject(LOG, "Book already exists: " + book.isbn());
        }
        books.save(book);
        LOG.info(() -> "Added book " + book.isbn());
    }

    public void updateBook(Book book) {
        getBook(book.isbn());
        books.save(book);
        LOG.info(() -> "Updated book " + book.isbn());
    }

    /** Removes a title and its copies, only when every copy is on the shelf. */
    public void removeBook(String isbn) {
        String key = getBook(isbn).isbn();
        List<BookCopy> owned = copiesOf(key);
        if (owned.stream().anyMatch(c -> c.status() != CopyStatus.AVAILABLE)) {
            throw Rules.reject(LOG, "Book has copies in use: " + key);
        }
        owned.forEach(c -> copies.delete(c.id()));
        books.delete(key);
        LOG.info(() -> "Removed book " + key);
    }

    public BookCopy addCopy(String isbn, String branchId) {
        Book book = getBook(isbn);
        getBranch(branchId);
        BookCopy copy = new BookCopy("C" + (++copySequence), book.isbn(), branchId);
        copies.save(copy);
        LOG.info(() -> "Added copy " + copy.id() + " of " + copy.isbn() + " at " + branchId);
        publishAvailable(copy);
        return copy;
    }

    public void removeCopy(String copyId) {
        if (getCopy(copyId).status() != CopyStatus.AVAILABLE) {
            throw Rules.reject(LOG, "Only an available copy can be removed: " + copyId);
        }
        copies.delete(copyId);
        LOG.info(() -> "Removed copy " + copyId);
    }

    public void dispatchTransfer(String copyId, String destinationBranchId) {
        BookCopy copy = getCopy(copyId);
        getBranch(destinationBranchId);
        if (copy.branchId().equals(destinationBranchId)) {
            throw Rules.reject(LOG, "Copy " + copyId + " is already at " + destinationBranchId);
        }
        copy.dispatchTo(destinationBranchId);
        LOG.info(() -> "Dispatched " + copyId + " to " + destinationBranchId);
    }

    public void receiveTransfer(String copyId) {
        BookCopy copy = getCopy(copyId);
        copy.arrive();
        LOG.info(() -> "Received " + copyId + " at " + copy.branchId());
        publishAvailable(copy);
    }

    public List<Book> search(SearchType type, String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        SearchStrategy strategy = SearchStrategyFactory.create(type);
        return books.findAll().stream().filter(b -> strategy.matches(b, query.trim())).toList();
    }

    public Book getBook(String isbn) { return Rules.require(books, "Book", Isbn.normalize(isbn), LOG); }
    public BookCopy getCopy(String id) { return Rules.require(copies, "Copy", id, LOG); }
    public Branch getBranch(String id) { return Rules.require(branches, "Branch", id, LOG); }

    public List<BookCopy> copiesOf(String isbn) {
        String key = Isbn.normalize(isbn);
        return copies.findAll().stream().filter(c -> c.isbn().equals(key)).toList();
    }

    public List<BookCopy> copiesAt(String branchId, CopyStatus status) {
        getBranch(branchId);
        return copies.findAll().stream()
                .filter(c -> c.branchId().equals(branchId) && c.status() == status).toList();
    }
}
