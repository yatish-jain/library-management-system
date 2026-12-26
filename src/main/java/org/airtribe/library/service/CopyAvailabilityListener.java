package org.airtribe.library.service;

import org.airtribe.library.model.BookCopy;

/** Observer: told whenever a copy becomes free (returned, added, transferred in, hold released). */
@FunctionalInterface
public interface CopyAvailabilityListener {
    void onCopyAvailable(BookCopy copy);
}
