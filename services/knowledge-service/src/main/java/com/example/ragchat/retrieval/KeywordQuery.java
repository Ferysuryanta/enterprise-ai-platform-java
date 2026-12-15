package com.example.ragchat.retrieval;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Mengubah pertanyaan bebas menjadi query full-text PostgreSQL yang aman.
 *
 * <p>Kata-kata digabung dengan OR ({@code |}) dan diurutkan oleh ts_rank, bukan AND,
 * karena pertanyaan sehari-hari berisi banyak kata yang tidak muncul di dokumen.
 * Hanya huruf dan angka yang lolos, jadi karakter khusus tsquery tidak bisa disuntikkan.
 */
public final class KeywordQuery {

    /** Kata umum bahasa Indonesia yang tidak membantu pencarian. */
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
     * @return string untuk {@code to_tsquery('simple', ?)}, atau {@code null} jika tidak ada kata penting.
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
