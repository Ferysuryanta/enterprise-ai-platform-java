package com.example.ragchat.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class EvalTest {

    @Test
    void parseMengabaikanKomentarDanBarisKosong() {
        List<EvalCase> cases = EvalCase.parse(List.of(
                "# komentar", "", "jatah cuti?|sop.pdf|1|12 hari"));
        assertThat(cases).containsExactly(new EvalCase("jatah cuti?", "sop.pdf", "1", "12 hari"));
    }

    @Test
    void parseMenolakBarisRusak() {
        assertThatThrownBy(() -> EvalCase.parse(List.of("tanpa kolom")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void datasetDiRepoValid() throws IOException {
        List<EvalCase> cases = EvalCase.parse(Files.readAllLines(Path.of("eval/questions.csv")));
        assertThat(cases).hasSize(31);
        assertThat(cases).allSatisfy(c -> assertThat(Path.of("eval/docs", c.source())).exists());
    }

    @Test
    void metrik() {
        RetrievalMetrics m = new RetrievalMetrics();
        m.add(1);
        m.add(2);
        m.add(0);
        m.add(4);
        assertThat(m.hitAt1()).isEqualTo(0.25);
        assertThat(m.hitAtK()).isEqualTo(0.75);
        assertThat(m.mrr()).isCloseTo((1 + 0.5 + 0.25) / 4, within(1e-12));
    }

    @Test
    void rankOfMembandingkanFileDanHalaman() {
        EvalCase c = new EvalCase("q", "sop.pdf", "2", "x");
        List<Document> docs = List.of(
                new Document("a", Map.of("source", "sop.pdf", "page_number", 1)),
                new Document("b", Map.of("source", "lain.pdf", "page_number", 2)),
                new Document("c", Map.of("source", "sop.pdf", "page_number", 2)));
        assertThat(EvalRunner.rankOf(c, docs)).isEqualTo(3);
        assertThat(EvalRunner.rankOf(c, docs.subList(0, 2))).isZero();
    }
}
