package org.airtribe.library.exception;

/** Base type for every domain failure, so callers can handle library errors in one place. */
public class LibraryException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public LibraryException(String message) { super(message); }
}
