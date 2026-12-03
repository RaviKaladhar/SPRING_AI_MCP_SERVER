package com.project.springAI.controller;

import com.project.springAI.service.ApiDocumentationRAGService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class DocumentationController {

    @Autowired
    private ApiDocumentationRAGService ragService;

    @GetMapping("/docs/search")
    public ResponseEntity<Map<String, Object>> searchDocumentation(
            @RequestParam String q,
            @RequestParam(defaultValue = "5") int limit) {
        
        if (q == null || q.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Bad Request",
                    "message", "Query parameter 'q' is required"
            ));
        }

        if (limit < 1 || limit > 20) {
            limit = 5;
        }

        List<ApiDocumentationRAGService.RetrievedDocument> results = ragService.search(q, limit);

        return ResponseEntity.ok(Map.of(
                "query", q,
                "resultCount", results.size(),
                "results", results
        ));
    }

    @GetMapping("/docs/sections")
    public ResponseEntity<Map<String, Object>> getDocumentationSections() {
        List<String> sections = ragService.getSections();
        
        return ResponseEntity.ok(Map.of(
                "total", sections.size(),
                "sections", sections
        ));
    }
}
