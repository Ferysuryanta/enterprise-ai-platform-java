package com.example.ragchat.retrieval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;

import org.junit.jupiter.api.Test;

class RankFusionTest {

    @Test
    void dokumenYangMunculDiKeduaDaftarNaikKeAtas() {
        List<RankFusion.Scored> fused = RankFusion.fuse(60,
                List.of("a", "b", "c"),
                List.of("c", "d"));

        assertThat(fused).extracting(RankFusion.Scored::id).containsExactly("c", "a", "b", "d");
        assertThat(fused.get(0).score()).isCloseTo(1.0 / 63 + 1.0 / 61, within(1e-12));
    }

    @Test
    void satuDaftarMempertahankanUrutan() {
        assertThat(RankFusion.fuse(60, List.of("x", "y", "z")))
                .extracting(RankFusion.Scored::id).containsExactly("x", "y", "z");
    }

    @Test
    void daftarKosong() {
        assertThat(RankFusion.fuse(60, List.of(), List.of())).isEmpty();
    }
}
