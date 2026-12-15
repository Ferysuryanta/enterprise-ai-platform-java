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
 * Ingest pipeline: PDF -> pages -> chunks -> embeddings -> pgvector.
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
        // Re-uploading the same file replaces the old version
        documentRepository.deleteBySource(fileName);

        Resource resource = new ByteArrayResource(pdfBytes) {
            @Override
            public String getFilename() {
                return fileName;
            }
        };

        // 1. Read the PDF page by page (page number metadata is kept)
        List<Document> pages = new PagePdfDocumentReader(resource).get();

        // 2. Split into token-based chunks
        List<Document> chunks = new TokenTextSplitter().apply(pages);

        // 3. Add the file name as source metadata and drop empty chunks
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
                    "No readable text found in this PDF (it may be a scan without OCR).");
        }

        // 4. Embed and store (done automatically by the VectorStore)
        vectorStore.add(withSource);
        return withSource.size();
    }
}
