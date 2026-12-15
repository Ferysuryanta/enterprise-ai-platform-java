package com.example.ragchat.retrieval;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Turns a free-form question into a safe PostgreSQL full-text query.
 *
 * <p>Terms are joined with OR ({@code |}) and ordered by ts_rank rather than AND,
 * because everyday questions contain many words that do not appear in the documents.
 * Only letters and digits pass through, so tsquery operators cannot be injected.
 */
public final class KeywordQuery {

    /** Common Indonesian (and a few English) words that do not help the search. */
    static final Set<String> STOPWORDS = Set.of(
            "yang", "dan", "di", "ke", "dari", "untuk", "dengan", "ini", "itu", "atau", "pada",
            "saya", "aku", "kamu", "anda", "apa", "apakah", "bagaimana", "gimana", "berapa",
            "kapan", "siapa", "kenapa", "mengapa", "dimana", "mana", "bisa", "boleh", "harus",
            "ada", "akan", "sudah", "belum", "jika", "kalau", "kalo", "agar", "supaya", "juga",
            "tidak", "nggak", "gak", "ga", "ya", "dong", "sih", "kok", "nya", "lah", "kah",
            "tolong", "mau", "ingin", "perlu", "cara", "the", "a", "is", "of", "to");

    private KeywordQuery() {
    }

    /**
     * @return a string for {@code to_tsquery('simple', ?)}, or {@code null} when no meaningful term remains.
     */
    public static String toTsQuery(String question) {
        if (question == null) {
            return null;
        }
        Set<String> terms = new LinkedHashSet<>();
        for (String raw : question.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (raw.length() >= 2 && !STOPWORDS.contains(raw)) {
                terms.add(raw);
            }
        }
        return terms.isEmpty() ? null : String.join(" | ", terms);
    }
}
