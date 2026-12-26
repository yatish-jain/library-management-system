package org.airtribe.library.notification;

import java.time.LocalDate;
import java.util.logging.Logger;
import org.airtribe.library.model.*;

/** Stand-in for an email or SMS channel. Logs ids only, to keep personal data out of logs. */
public class LoggingNotifier implements NotificationListener {
    private static final Logger LOG = Logger.getLogger(LoggingNotifier.class.getName());

    @Override
    public void onBookReady(Patron patron, Book book, Branch branch, LocalDate holdUntil) {
        LOG.info(() -> "NOTIFY patron " + patron.id() + ": '" + book.title() + "' is ready at "
                + branch.name() + " until " + holdUntil);
    }
}
