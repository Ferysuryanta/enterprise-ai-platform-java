package com.example.ragchat.document;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/**
 * Pipeline ingest: PDF -> halaman -> chunk -> embedding -> pgvector.
 */
@Service
public class IngestService {

    public static final String SOURCE_KEY = "source";

    private final VectorStore vectorStore;
    private final DocumentRepository documentRepository;

    public IngestService(VectorStore vectorStore, DocumentRepository documentRepository) {
        this.vectorStore = vectorStore;
        this.documentRepository = documentRepository;
    }

    public int ingest(String fileName, byte[] pdfBytes) {
        // Unggah ulang file yang sama = ganti versi lama
        documentRepository.deleteBySource(fileName);

        Resource resource = new ByteArrayResource(pdfBytes) {
            @Override
            public String getFilename() {
                return fileName;
            }
        };

        // 1. Baca PDF per halaman (metadata nomor halaman ikut terbawa)
        List<Document> pages = new PagePdfDocumentReader(resource).get();

        // 2. Pecah jadi chunk berbasis token
        List<Document> chunks = new TokenTextSplitter().apply(pages);

        // 3. Tambahkan nama file sebagai metadata sumber, buang chunk kosong
        List<Document> withSource = chunks.stream()
                .filter(c -> c.getText() != null && !c.getText().isBlank())
                .map(c -> {
                    Map<String, Object> metadata = new HashMap<>(c.getMetadata());
                    metadata.put(SOURCE_KEY, fileName);
                    return new Document(c.getText(), metadata);
                })
                .toList();

        if (withSource.isEmpty()) {
            throw new IllegalArgumentException(
                    "Tidak ada teks yang bisa dibaca dari PDF ini (mungkin hasil scan tanpa OCR).");
        }

        // 4. Embedding + simpan (dilakukan otomatis oleh VectorStore)
        vectorStore.add(withSource);
        return withSource.size();
    }
}
