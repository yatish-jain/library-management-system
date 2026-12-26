package org.airtribe.library.notification;

import java.time.LocalDate;
import org.airtribe.library.model.*;

/** Observer: told when a reserved book is ready for pickup. */
public interface NotificationListener {
    void onBookReady(Patron patron, Book book, Branch branch, LocalDate holdUntil);
}
