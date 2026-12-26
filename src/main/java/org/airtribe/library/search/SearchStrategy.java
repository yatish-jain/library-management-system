package org.airtribe.library.search;

import org.airtribe.library.model.Book;

/** Strategy: one way of matching a book against a query. */
@FunctionalInterface
public interface SearchStrategy {
    boolean matches(Book book, String query);
}
