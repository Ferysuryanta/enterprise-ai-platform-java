package com.example.ragchat.eval;

import java.util.ArrayList;
import java.util.List;

/**
 * Satu pertanyaan uji: jawaban yang benar ada di file dan halaman tertentu, dan jawaban
 * model diharapkan memuat kata kunci tertentu.
 */
public record EvalCase(String question, String source, String page, String keyword) {

    /** Format baris: {@code pertanyaan|file|halaman|kata_kunci}. Baris kosong dan {@code #} diabaikan. */
    public static List<EvalCase> parse(List<String> lines) {
        List<EvalCase> cases = new ArrayList<>();
        for (int n = 0; n < lines.size(); n++) {
            String line = lines.get(n).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\\|", -1);
            if (f.length != 4 || f[0].isBlank() || f[1].isBlank() || f[2].isBlank()) {
                throw new IllegalArgumentException("Baris " + (n + 1) + " tidak valid: " + line);
            }
            cases.add(new EvalCase(f[0].strip(), f[1].strip(), f[2].strip(), f[3].strip()));
        }
        return cases;
    }

    public boolean matches(String fileName, String pageNumber) {
        return source.equals(fileName) && page.equals(pageNumber);
    }
}
