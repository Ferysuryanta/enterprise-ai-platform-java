package com.example.ragchat.eval;

/**
 * Akumulator metrik retrieval: hit@1, hit@k (jawaban benar ada di k chunk teratas) dan
 * MRR (rata-rata 1/peringkat chunk benar pertama; 0 jika tidak ditemukan).
 */
public final class RetrievalMetrics {

    private int total;
    private int hitAt1;
    private int hitAtK;
    private double reciprocalRankSum;

    /** @param rank peringkat (mulai 1) chunk benar pertama, atau 0 jika tidak ada di hasil */
    public void add(int rank) {
        total++;
        if (rank == 1) {
            hitAt1++;
        }
        if (rank >= 1) {
            hitAtK++;
            reciprocalRankSum += 1.0 / rank;
        }
    }

    public int total() {
        return total;
    }

    public double hitAt1() {
        return total == 0 ? 0 : (double) hitAt1 / total;
    }

    public double hitAtK() {
        return total == 0 ? 0 : (double) hitAtK / total;
    }

    public double mrr() {
        return total == 0 ? 0 : reciprocalRankSum / total;
    }
}
