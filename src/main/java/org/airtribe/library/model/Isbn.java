package org.airtribe.library.model;

/** ISBN normalisation and format validation (checksums are deliberately not verified). */
public final class Isbn {
    private Isbn() { }

    public static String normalize(String raw) {
        String isbn = Text.require(raw, "ISBN").replaceAll("[\\s-]", "").toUpperCase(java.util.Locale.ROOT);
        if (!isbn.matches("\\d{13}|\\d{9}[\\dX]")) {
            throw new IllegalArgumentException("ISBN must have 10 or 13 characters: " + raw);
        }
        return isbn;
    }
}
