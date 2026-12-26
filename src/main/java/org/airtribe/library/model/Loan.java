package org.airtribe.library.model;

import java.time.LocalDate;
import java.util.Optional;

public class Loan {
    private final String id;
    private final String patronId;
    private final String copyId;
    private final String isbn;
    private final LocalDate borrowedOn;
    private final LocalDate dueOn;
    private LocalDate returnedOn;

    public Loan(String id, String patronId, String copyId, String isbn, LocalDate borrowedOn, LocalDate dueOn) {
        this.id = id;
        this.patronId = patronId;
        this.copyId = copyId;
        this.isbn = isbn;
        this.borrowedOn = borrowedOn;
        this.dueOn = dueOn;
    }

    public String id() { return id; }
    public String patronId() { return patronId; }
    public String copyId() { return copyId; }
    public String isbn() { return isbn; }
    public LocalDate borrowedOn() { return borrowedOn; }
    public LocalDate dueOn() { return dueOn; }
    public Optional<LocalDate> returnedOn() { return Optional.ofNullable(returnedOn); }
    public boolean isActive() { return returnedOn == null; }
    public boolean isOverdue(LocalDate today) { return returnedOn().orElse(today).isAfter(dueOn); }
    public void close(LocalDate date) { returnedOn = date; }
}
