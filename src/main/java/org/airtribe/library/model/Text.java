package org.airtribe.library.model;

/** Package-private argument checks shared by the model types. */
final class Text {
    private Text() { }

    static String require(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
