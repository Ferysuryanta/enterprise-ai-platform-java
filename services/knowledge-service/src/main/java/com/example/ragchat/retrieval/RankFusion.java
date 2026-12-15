package com.example.ragchat.retrieval;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reciprocal Rank Fusion (Cormack dkk., 2009): skor = jumlah 1 / (k + peringkat) di tiap daftar.
 *
 * <p>Dipakai karena skor BM25/ts_rank dan skor cosine tidak sebanding; RRF hanya memakai
 * urutan, jadi tidak perlu normalisasi skor.
 */
public final class RankFusion {

    public static final int DEFAULT_K = 60;

    private RankFusion() {
    }

    /**
     * @param rankings beberapa daftar id, masing-masing sudah urut dari paling relevan
     * @return id beserta skor RRF, urut menurun; urutan kemunculan pertama memecah skor seri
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
