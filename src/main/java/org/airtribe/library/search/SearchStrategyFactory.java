package org.airtribe.library.search;

import java.util.Locale;

/** Factory: maps a search type to its strategy. */
public final class SearchStrategyFactory {
    private SearchStrategyFactory() { }

    public static SearchStrategy create(SearchType type) {
        return switch (type) {
            case TITLE -> (book, query) -> containsIgnoreCase(book.title(), query);
            case AUTHOR -> (book, query) -> containsIgnoreCase(book.author(), query);
            case ISBN -> (book, query) -> book.isbn().equalsIgnoreCase(query.replaceAll("[\\s-]", ""));
        };
    }

    private static boolean containsIgnoreCase(String text, String query) {
        return text.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }
}
