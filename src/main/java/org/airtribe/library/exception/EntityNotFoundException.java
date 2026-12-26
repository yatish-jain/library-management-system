package org.airtribe.library.exception;

public class EntityNotFoundException extends LibraryException {
    private static final long serialVersionUID = 1L;

    public EntityNotFoundException(String type, String id) { super(type + " not found: " + id); }
}
