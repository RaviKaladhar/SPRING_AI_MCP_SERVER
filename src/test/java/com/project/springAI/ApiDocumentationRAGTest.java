package com.project.springAI;

import com.project.springAI.service.ApiDocumentationRAGService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("API Documentation RAG Tests")
class ApiDocumentationRAGTest {

    private final ApiDocumentationRAGService ragService = new ApiDocumentationRAGService();

    @Test
    @DisplayName("Should search and retrieve relevant documentation")
    void testSearchRetrievesRelevantDocs() {
        var results = ragService.search("authentication", 5);
        
        assertNotNull(results);
        assertTrue(results.size() > 0);
        assertTrue(results.stream()
                .anyMatch(doc -> doc.section.toLowerCase().contains("auth")));
    }

    @Test
    @DisplayName("Should rank results by relevance")
    void testResultsRankedByRelevance() {
        var results = ragService.search("ticket status update", 5);
        
        assertTrue(results.size() > 1);
        assertTrue(results.get(0).relevanceScore >= results.get(1).relevanceScore);
    }

    @Test
    @DisplayName("Should handle empty query")
    void testEmptyQueryReturnsEmpty() {
        var results = ragService.search("", 5);
        assertEquals(0, results.size());
    }

    @Test
    @DisplayName("Should respect limit parameter")
    void testLimitParameterEnforced() {
        var results = ragService.search("api", 2);
        assertTrue(results.size() <= 2);
    }

    @Test
    @DisplayName("Should retrieve error documentation")
    void testErrorCodeRetrieval() {
        var results = ragService.search("error codes 404", 5);
        
        assertTrue(results.size() > 0);
        assertTrue(results.stream()
                .anyMatch(doc -> doc.content.toLowerCase().contains("404")));
    }

    @Test
    @DisplayName("Should retrieve rate limiting info")
    void testRateLimitingRetrieval() {
        var results = ragService.search("rate limit requests", 5);
        
        assertTrue(results.size() > 0);
        assertTrue(results.stream()
                .anyMatch(doc -> doc.content.toLowerCase().contains("limit")));
    }
}
