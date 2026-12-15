package com.example.ragchat.eval;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.example.ragchat.chat.ChatService;
import com.example.ragchat.chat.ContextBuilder;
import com.example.ragchat.document.IngestService;
import com.example.ragchat.retrieval.HybridRetriever;
import com.example.ragchat.retrieval.RetrievalMode;

/**
 * Evaluasi RAG. Jalankan dari folder services/knowledge-service:
 *
 * <pre>
 * mvn spring-boot:run -Dspring-boot.run.profiles=eval
 * mvn spring-boot:run -Dspring-boot.run.profiles=eval -Dspring-boot.run.arguments=--app.eval.generate=true
 * </pre>
 *
 * Mengunggah dokumen di {@code eval/docs}, menjalankan setiap pertanyaan di {@code eval/questions.csv}
 * dengan mode VECTOR, KEYWORD dan HYBRID, lalu menulis hasilnya ke {@code eval/results.md}.
 */
@Slf4j
@Component
@Profile("eval")
@Order(10)
public class EvalRunner implements ApplicationRunner {

    private final IngestService ingestService;
    private final HybridRetriever retriever;
    private final ChatService chatService;
    private final ConfigurableApplicationContext context;
    private final Path dir;
    private final int topK;
    private final boolean generate;
    private final String chatModelName;
    private final String embeddingModelName;

    public EvalRunner(IngestService ingestService, HybridRetriever retriever, ChatService chatService,
                      ConfigurableApplicationContext context,
                      @Value("${app.eval.dir:eval}") String dir,
                      @Value("${app.rag.top-k:5}") int topK,
                      @Value("${app.eval.generate:false}") boolean generate,
                      @Value("${spring.ai.ollama.chat.model:?}") String chatModelName,
                      @Value("${spring.ai.ollama.embedding.model:?}") String embeddingModelName) {
        this.ingestService = ingestService;
        this.retriever = retriever;
        this.chatService = chatService;
        this.context = context;
        this.dir = Path.of(dir);
        this.topK = topK;
        this.generate = generate;
        this.chatModelName = chatModelName;
        this.embeddingModelName = embeddingModelName;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        int chunks = ingestDocs();
        List<EvalCase> cases = EvalCase.parse(Files.readAllLines(dir.resolve("questions.csv")));
        log.info("Eval: {} pertanyaan, {} chunk", cases.size(), chunks);

        Map<RetrievalMode, RetrievalMetrics> metrics = new EnumMap<>(RetrievalMode.class);
        List<String> misses = new ArrayList<>();
        for (RetrievalMode mode : RetrievalMode.values()) {
            RetrievalMetrics m = new RetrievalMetrics();
            for (EvalCase c : cases) {
                int rank = rankOf(c, retriever.retrieve(c.question(), mode, topK));
                m.add(rank);
                if (mode == RetrievalMode.HYBRID && rank != 1) {
                    misses.add("- `%s` -> peringkat %s (harusnya %s hal. %s)"
                            .formatted(c.question(), rank == 0 ? "tidak ditemukan" : rank, c.source(), c.page()));
                }
            }
            metrics.put(mode, m);
        }

        String answerSection = generate ? evaluateAnswers(cases) : "Dilewati (jalankan dengan `--app.eval.generate=true`).";
        Files.writeString(dir.resolve("results.md"), report(cases.size(), chunks, metrics, misses, answerSection));
        log.info("Hasil ditulis ke {}", dir.resolve("results.md").toAbsolutePath());
        System.exit(SpringApplication.exit(context, () -> 0));
    }

    private int ingestDocs() throws IOException {
        int total = 0;
        try (Stream<Path> files = Files.list(dir.resolve("docs"))) {
            for (Path pdf : files.filter(p -> p.toString().endsWith(".pdf")).sorted().toList()) {
                total += ingestService.ingest(pdf.getFileName().toString(), Files.readAllBytes(pdf));
            }
        }
        return total;
    }

    static int rankOf(EvalCase c, List<Document> docs) {
        for (int i = 0; i < docs.size(); i++) {
            Map<String, Object> md = docs.get(i).getMetadata();
            if (c.matches(String.valueOf(md.get(IngestService.SOURCE_KEY)),
                    String.valueOf(md.get(ContextBuilder.PAGE_KEY)))) {
                return i + 1;
            }
        }
        return 0;
    }

    private String evaluateAnswers(List<EvalCase> cases) {
        int correct = 0;
        long totalMs = 0;
        List<String> wrong = new ArrayList<>();
        for (EvalCase c : cases) {
            long t0 = System.nanoTime();
            String answer = chatService.ask(c.question()).answer();
            totalMs += (System.nanoTime() - t0) / 1_000_000;
            if (answer.toLowerCase(Locale.ROOT).contains(c.keyword().toLowerCase(Locale.ROOT))) {
                correct++;
            } else {
                wrong.add("- `%s` -> \"%s\"".formatted(c.question(), answer.replace("\n", " ").strip()));
            }
        }
        return """
                Mode: HYBRID. Jawaban dianggap benar jika memuat kata kunci yang diharapkan
                (pemeriksaan sederhana; cek sampel jawaban secara manual).

                | Metrik | Nilai |
                | --- | --- |
                | Jawaban memuat kata kunci | %d/%d (%.0f%%) |
                | Rata-rata waktu per pertanyaan | %d ms |

                %s
                """.formatted(correct, cases.size(), 100.0 * correct / cases.size(), totalMs / cases.size(),
                wrong.isEmpty() ? "" : "Jawaban yang tidak memuat kata kunci:\n\n" + String.join("\n", wrong));
    }

    private String report(int n, int chunks, Map<RetrievalMode, RetrievalMetrics> metrics,
                          List<String> misses, String answerSection) {
        StringBuilder sb = new StringBuilder("""
                # Hasil evaluasi RAG

                Model chat: `%s`, embedding: `%s`, top-k: %d, %d pertanyaan, %d chunk.

                ## Retrieval

                | Mode | Hit@1 | Hit@%d | MRR |
                | --- | --- | --- | --- |
                """.formatted(chatModelName, embeddingModelName, topK, n, chunks, topK));
        metrics.forEach((mode, m) -> sb.append("| %s | %.0f%% | %.0f%% | %.3f |%n"
                .formatted(mode, 100 * m.hitAt1(), 100 * m.hitAtK(), m.mrr())));
        if (!misses.isEmpty()) {
            sb.append("\nPertanyaan yang tidak menempatkan halaman benar di peringkat 1 (HYBRID):\n\n")
                    .append(String.join("\n", misses)).append('\n');
        }
        sb.append("\n## Jawaban\n\n").append(answerSection).append('\n');
        return sb.toString();
    }
}
