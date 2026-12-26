package org.airtribe.library.recommendation;

import java.util.*;
import org.airtribe.library.model.Book;

/** Scores by affinity to authors and genres already read, plus stated preferences. O(reads + books). */
public class ContentBasedStrategy implements RecommendationStrategy {
    @Override
    public Map<String, Double> score(RecommendationContext context) {
        Map<String, Integer> genres = new HashMap<>();
        Map<String, Integer> authors = new HashMap<>();
        context.patron().preferredGenres().forEach(g -> genres.merge(g.toLowerCase(Locale.ROOT), 1, Integer::sum));
        for (String isbn : context.ownReads()) {
            Book book = context.catalog().get(isbn);
            if (book != null) {
                genres.merge(book.genre().toLowerCase(Locale.ROOT), 1, Integer::sum);
                authors.merge(book.author().toLowerCase(Locale.ROOT), 1, Integer::sum);
            }
        }
        Map<String, Double> scores = new HashMap<>();
        for (Book book : context.catalog().values()) {
            double score = genres.getOrDefault(book.genre().toLowerCase(Locale.ROOT), 0)
                    + 2.0 * authors.getOrDefault(book.author().toLowerCase(Locale.ROOT), 0);
            if (score > 0) {
                scores.put(book.isbn(), score);
            }
        }
        return scores;
    }
}
