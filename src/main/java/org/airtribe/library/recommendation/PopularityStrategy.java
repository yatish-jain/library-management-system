package org.airtribe.library.recommendation;

import java.util.*;

/** Number of distinct readers; covers patrons with no history (cold start). */
public class PopularityStrategy implements RecommendationStrategy {
    @Override
    public Map<String, Double> score(RecommendationContext context) {
        Map<String, Double> scores = new HashMap<>();
        context.readsByPatron().values()
                .forEach(reads -> reads.forEach(isbn -> scores.merge(isbn, 1.0, Double::sum)));
        return scores;
    }
}
