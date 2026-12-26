package org.airtribe.library.recommendation;

import java.util.Map;

/** Strategy: returns a non-negative score per ISBN. Absent means zero. */
public interface RecommendationStrategy {
    Map<String, Double> score(RecommendationContext context);
}
