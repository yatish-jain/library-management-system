package org.airtribe.library.recommendation;

import java.util.*;
import org.airtribe.library.model.*;

/** Read-only snapshot a strategy scores against. */
public record RecommendationContext(Patron patron, Map<String, Book> catalog,
                                    Map<String, Set<String>> readsByPatron) {
    public Set<String> ownReads() {
        return readsByPatron.getOrDefault(patron.id(), Set.of());
    }
}
