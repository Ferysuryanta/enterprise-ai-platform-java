package com.example.ragchat.eval;

import java.util.ArrayList;
import java.util.List;

/**
 * One test question: the correct answer is on a given file and page, and the model's
 * answer is expected to contain a given keyword.
 */
public record EvalCase(String question, String source, String page, String keyword) {

    /** Line format: {@code question|file|page|keyword}. Empty lines and lines starting with {@code #} are ignored. */
    public static List<EvalCase> parse(List<String> lines) {
        List<EvalCase> cases = new ArrayList<>();
        for (int n = 0; n < lines.size(); n++) {
            String line = lines.get(n).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\\|", -1);
            if (f.length != 4 || f[0].isBlank() || f[1].isBlank() || f[2].isBlank()) {
                throw new IllegalArgumentException("Invalid line " + (n + 1) + ": " + line);
            }
            cases.add(new EvalCase(f[0].strip(), f[1].strip(), f[2].strip(), f[3].strip()));
        }
        return cases;
    }

    public boolean matches(String fileName, String pageNumber) {
        return source.equals(fileName) && page.equals(pageNumber);
    }
}
