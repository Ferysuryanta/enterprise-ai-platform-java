package com.example.ragchat.retrieval;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class KeywordQueryTest {

    @Test
    void membuangStopwordDanMenggabungDenganOr() {
        assertThat(KeywordQuery.toTsQuery("Berapa jatah cuti tahunan saya?"))
                .isEqualTo("jatah | cuti | tahunan");
    }

    @Test
    void mempertahankanKodeDanAngka() {
        assertThat(KeywordQuery.toTsQuery("form FRM-FIN-07 dipakai untuk apa"))
                .isEqualTo("form | frm | fin | 07 | dipakai");
    }

    @Test
    void karakterKhususTsqueryTidakLolos() {
        assertThat(KeywordQuery.toTsQuery("cuti' & !(lembur) | :* <->"))
                .isEqualTo("cuti | lembur");
    }

    @Test
    void kosongJikaHanyaStopword() {
        assertThat(KeywordQuery.toTsQuery("apa ya?")).isNull();
        assertThat(KeywordQuery.toTsQuery(null)).isNull();
    }
}
