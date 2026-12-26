package org.airtribe.library;

import java.time.Clock;
import java.util.Map;
import org.airtribe.library.model.*;
import org.airtribe.library.notification.LoggingNotifier;
import org.airtribe.library.recommendation.*;
import org.airtribe.library.repository.*;
import org.airtribe.library.service.*;

/** Composition root: the only place that chooses concrete implementations. */
public class Library {
    private final PatronService patrons;
    private final InventoryService inventory;
    private final ReservationService reservations;
    private final LendingService lending;
    private final RecommendationService recommendations;

    public Library(Clock clock) {
        Repository<Book> books = new InMemoryRepository<>(Book::isbn);
        patrons = new PatronService(new InMemoryRepository<>(Patron::id));
        inventory = new InventoryService(books, new InMemoryRepository<>(BookCopy::id),
                new InMemoryRepository<>(Branch::id));
        reservations = new ReservationService(new InMemoryRepository<>(Reservation::id), inventory, patrons, clock);
        lending = new LendingService(new InMemoryRepository<>(Loan::id), inventory, patrons, reservations, clock);
        recommendations = new RecommendationService(books, patrons, lending, new HybridStrategy(Map.of(
                new CollaborativeStrategy(), 0.5,
                new ContentBasedStrategy(), 0.4,
                new PopularityStrategy(), 0.1)));
        inventory.addListener(reservations);
        reservations.addListener(new LoggingNotifier());
    }

    public PatronService patrons() { return patrons; }
    public InventoryService inventory() { return inventory; }
    public ReservationService reservations() { return reservations; }
    public LendingService lending() { return lending; }
    public RecommendationService recommendations() { return recommendations; }
}
