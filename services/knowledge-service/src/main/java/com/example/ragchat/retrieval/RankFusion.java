package com.example.ragchat.retrieval;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reciprocal Rank Fusion (Cormack et al., 2009): score = sum of 1 / (k + rank) across the lists.
 *
 * <p>Used because BM25/ts_rank scores and cosine scores are not comparable; RRF only uses
 * the order, so no score normalisation is needed.
 */
public final class RankFusion {

    public static final int DEFAULT_K = 60;

    private RankFusion() {
    }

    /**
     * @param rankings several lists of ids, each already ordered from most relevant
     * @return ids with their RRF score in descending order; first appearance breaks ties
     */
    @SafeVarargs
    public static List<Scored> fuse(int k, List<String>... rankings) {
        Map<String, Double> scores = new LinkedHashMap<>();
        for (List<String> ranking : rankings) {
            for (int i = 0; i < ranking.size(); i++) {
                scores.merge(ranking.get(i), 1.0 / (k + i + 1), Double::sum);
            }
        }
        List<Scored> out = new ArrayList<>();
        scores.forEach((id, s) -> out.add(new Scored(id, s)));
        out.sort((a, b) -> Double.compare(b.score(), a.score()));
        return out;
    }

    public record Scored(String id, double score) {
    }
}
