package org.airtribe.library.model;

/**
 * Bibliographic record of a title; physical items are {@link BookCopy}.
 * Immutable: an update replaces the record, and the ISBN is its identity.
 */
public record Book(String isbn, String title, String author, int publicationYear, String genre) {
    public Book {
        isbn = Isbn.normalize(isbn);
        title = Text.require(title, "Title");
        author = Text.require(author, "Author");
        genre = Text.require(genre, "Genre");
        if (publicationYear < 1 || publicationYear > java.time.Year.now().getValue() + 1) {
            throw new IllegalArgumentException("Invalid publication year: " + publicationYear);
        }
    }
}
