package org.airtribe.library.service;

import java.util.*;
import java.util.stream.Collectors;
import org.airtribe.library.model.*;
import org.airtribe.library.recommendation.*;
import org.airtribe.library.repository.Repository;

public class RecommendationService {
    private final Repository<Book> books;
    private final PatronService patrons;
    private final LendingService lending;
    private final RecommendationStrategy strategy;

    public RecommendationService(Repository<Book> books, PatronService patrons,
                                 LendingService lending, RecommendationStrategy strategy) {
        this.books = books;
        this.patrons = patrons;
        this.lending = lending;
        this.strategy = strategy;
    }

    /** Top-k unread titles using a size-bounded min-heap: O(n log k). */
    public List<Book> recommend(String patronId, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be positive");
        }
        Map<String, Book> catalog = books.findAll().stream().collect(Collectors.toMap(Book::isbn, b -> b));
        Map<String, Set<String>> reads = lending.allLoans().stream().collect(Collectors.groupingBy(
                Loan::patronId, Collectors.mapping(Loan::isbn, Collectors.toSet())));
        RecommendationContext context = new RecommendationContext(patrons.get(patronId), catalog, reads);

        Comparator<Map.Entry<String, Double>> worstFirst = Map.Entry.<String, Double>comparingByValue()
                .thenComparing(Map.Entry.comparingByKey(Comparator.reverseOrder()));
        PriorityQueue<Map.Entry<String, Double>> top = new PriorityQueue<>(worstFirst);
        for (Map.Entry<String, Double> entry : strategy.score(context).entrySet()) {
            if (catalog.containsKey(entry.getKey()) && !context.ownReads().contains(entry.getKey())) {
                top.add(entry);
                if (top.size() > limit) {
                    top.poll();
                }
            }
        }
        List<Book> result = new ArrayList<>();
        while (!top.isEmpty()) {
            result.add(catalog.get(top.poll().getKey()));
        }
        Collections.reverse(result);
        return result;
    }
}
