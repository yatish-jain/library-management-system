package org.airtribe.library.model;

import java.util.Set;

/** A library member. Borrowing history is derived from loans, not duplicated here. */
public record Patron(String id, String name, String email, Set<String> preferredGenres) {
    public Patron {
        id = Text.require(id, "Patron id");
        name = Text.require(name, "Name");
        email = Text.require(email, "Email");
        if (!email.matches("[^@\\s]+@[^@\\s]+")) {
            throw new IllegalArgumentException("Invalid email: " + email);
        }
        preferredGenres = Set.copyOf(preferredGenres);
    }
}
