package org.airtribe.library.recommendation;

import java.util.*;

/** "Readers like you": other patrons' books, weighted by Jaccard similarity of reading sets. */
public class CollaborativeStrategy implements RecommendationStrategy {
    @Override
    public Map<String, Double> score(RecommendationContext context) {
        Set<String> mine = context.ownReads();
        Map<String, Double> scores = new HashMap<>();
        context.readsByPatron().forEach((patronId, theirs) -> {
            if (patronId.equals(context.patron().id())) {
                return;
            }
            long shared = theirs.stream().filter(mine::contains).count();
            if (shared > 0) {
                double similarity = (double) shared / (mine.size() + theirs.size() - shared);
                theirs.forEach(isbn -> scores.merge(isbn, similarity, Double::sum));
            }
        });
        return scores;
    }
}
