package com.example.ragchat.eval;

/**
 * Accumulates retrieval metrics: hit@1, hit@k (the correct chunk is in the top k) and
 * MRR (mean of 1/rank of the first correct chunk; 0 when it is not found).
 */
public final class RetrievalMetrics {

    private int total;
    private int hitAt1;
    private int hitAtK;
    private double reciprocalRankSum;

    /** @param rank 1-based rank of the first correct chunk, or 0 when it is not in the results */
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
