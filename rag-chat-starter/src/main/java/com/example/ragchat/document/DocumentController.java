package com.example.ragchat.document;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/documents")
public class DocumentController {

    private final IngestService ingestService;
    private final DocumentRepository documentRepository;

    public DocumentController(IngestService ingestService, DocumentRepository documentRepository) {
        this.ingestService = ingestService;
        this.documentRepository = documentRepository;
    }

    @PostMapping
    public ResponseEntity<IngestResult> upload(@RequestParam("file") MultipartFile file) throws IOException {
        String name = file.getOriginalFilename();
        if (file.isEmpty() || name == null || !name.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Kirim satu file PDF yang tidak kosong.");
        }
        int chunks = ingestService.ingest(name, file.getBytes());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IngestResult(name, chunks));
    }

    @GetMapping
    public List<DocumentRepository.DocumentSummary> list() {
        return documentRepository.findAll();
    }

    @DeleteMapping("/{fileName}")
    public ResponseEntity<Void> delete(@PathVariable String fileName) {
        int deleted = documentRepository.deleteBySource(fileName);
        return deleted > 0 ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    public record IngestResult(String fileName, int chunks) {
    }
}
