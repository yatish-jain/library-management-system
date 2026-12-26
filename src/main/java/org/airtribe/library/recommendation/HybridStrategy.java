package org.airtribe.library.recommendation;

import java.util.*;

/** Composite: normalises each strategy to [0,1] before weighting, so no scale dominates. */
public class HybridStrategy implements RecommendationStrategy {
    private final Map<RecommendationStrategy, Double> weighted;

    public HybridStrategy(Map<RecommendationStrategy, Double> weighted) { this.weighted = Map.copyOf(weighted); }

    @Override
    public Map<String, Double> score(RecommendationContext context) {
        Map<String, Double> total = new HashMap<>();
        weighted.forEach((strategy, weight) -> {
            Map<String, Double> scores = strategy.score(context);
            double max = scores.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
            if (max > 0) {
                scores.forEach((isbn, s) -> total.merge(isbn, weight * s / max, Double::sum));
            }
        });
        return total;
    }
}
