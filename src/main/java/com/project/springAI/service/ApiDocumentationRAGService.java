package com.project.springAI.service;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ApiDocumentationRAGService {

    private final List<DocumentChunk> documentChunks;

    public ApiDocumentationRAGService() {
        this.documentChunks = initializeDocumentChunks();
    }

    private List<DocumentChunk> initializeDocumentChunks() {
        List<DocumentChunk> chunks = new ArrayList<>();
        
        chunks.add(new DocumentChunk("Authentication", "All endpoints require Bearer token authentication. Include Authorization header: Authorization: Bearer YOUR_API_TOKEN"));
        chunks.add(new DocumentChunk("Authentication", "API keys can be generated from the dashboard. Navigate to Settings > API Keys and click Generate New Key."));
        chunks.add(new DocumentChunk("Authentication", "OAuth2 is supported for server-to-server authentication. Use the /auth/oauth endpoint with client credentials."));
        
        chunks.add(new DocumentChunk("Create Ticket", "POST /tickets creates a new support ticket. Request body requires title, description, priority, and assignedTo fields."));
        chunks.add(new DocumentChunk("Create Ticket", "Returns 201 Created with ticket ID. Priority levels: LOW, MEDIUM, HIGH, CRITICAL. SLA depends on priority."));
        chunks.add(new DocumentChunk("Create Ticket", "Error 400 if invalid fields. Error 401 if unauthorized. Error 500 if server error."));
        
        chunks.add(new DocumentChunk("Get Ticket", "GET /tickets/{id} retrieves details of a specific ticket. Path parameter id is the ticket ID (integer)."));
        chunks.add(new DocumentChunk("Get Ticket", "Returns 200 OK with ticket details including status, priority, timestamps. Error 404 if ticket not found."));
        
        chunks.add(new DocumentChunk("Update Status", "PATCH /tickets/{id}/status updates ticket status. Valid transitions: OPEN->IN_PROGRESS, IN_PROGRESS->RESOLVED, RESOLVED->CLOSED."));
        chunks.add(new DocumentChunk("Update Status", "Cannot go backwards (CLOSED is terminal). Can reopen resolved tickets using REOPENED status."));
        
        chunks.add(new DocumentChunk("Search Docs", "GET /docs/search?q=query searches API documentation using RAG. Returns most relevant sections with relevance scores."));
        chunks.add(new DocumentChunk("Search Docs", "Query parameter: q (required, string). Optional: limit (1-20, default 5). Returns array of relevant doc sections."));
        
        chunks.add(new DocumentChunk("Error Codes", "400 Bad Request: malformed request or invalid parameters. 401 Unauthorized: missing/invalid authentication."));
        chunks.add(new DocumentChunk("Error Codes", "404 Not Found: resource doesn't exist. 500 Internal Server Error: server encountered error."));
        chunks.add(new DocumentChunk("Error Codes", "429 Too Many Requests: rate limit exceeded. Check X-RateLimit-* headers and Retry-After header."));
        
        chunks.add(new DocumentChunk("Rate Limiting", "1000 requests per hour per API key. 100 requests per minute per API key."));
        chunks.add(new DocumentChunk("Rate Limiting", "Response headers: X-RateLimit-Limit, X-RateLimit-Remaining, X-RateLimit-Reset (Unix timestamp)."));
        
        chunks.add(new DocumentChunk("Priority Levels", "LOW: 7 day SLA, non-urgent. MEDIUM: 3 day SLA, standard. HIGH: 1 day SLA, urgent."));
        chunks.add(new DocumentChunk("Priority Levels", "CRITICAL: 4 hour SLA, system down. Priority affects ticket routing and response time."));
        
        chunks.add(new DocumentChunk("Status Values", "OPEN: ticket created, not started. IN_PROGRESS: team working on it. RESOLVED: fixed, awaiting confirmation."));
        chunks.add(new DocumentChunk("Status Values", "CLOSED: completed, archived. REOPENED: previously resolved issue returned."));
        
        chunks.add(new DocumentChunk("Webhooks", "Subscribe to events: ticket.created, ticket.updated, ticket.status_changed, ticket.resolved."));
        chunks.add(new DocumentChunk("Webhooks", "POST /webhooks with url and events array to register. Events sent as HTTP POST to your endpoint."));
        
        chunks.add(new DocumentChunk("Code Examples", "cURL: curl -X POST https://api.supportai.local/v1/tickets -H 'Authorization: Bearer TOKEN' -d '{json}'"));
        chunks.add(new DocumentChunk("Code Examples", "Python: use requests library. requests.post(url, headers=headers, json=payload)"));
        
        return chunks;
    }

    public List<RetrievedDocument> search(String query, int limit) {
        if (query == null || query.trim().isEmpty()) {
            return List.of();
        }

        String[] queryTerms = query.toLowerCase().split("\\s+");
        
        return documentChunks.stream()
                .map(chunk -> {
                    double score = calculateRelevance(chunk, queryTerms);
                    return new RetrievedDocument(chunk.section, chunk.content, score);
                })
                .filter(doc -> doc.relevanceScore > 0)
                .sorted(Comparator.comparingDouble((RetrievedDocument d) -> d.relevanceScore).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    private double calculateRelevance(DocumentChunk chunk, String[] queryTerms) {
        String content = (chunk.section + " " + chunk.content).toLowerCase();
        double score = 0;

        for (String term : queryTerms) {
            if (chunk.section.toLowerCase().contains(term)) {
                score += 3.0;
            }
            if (content.contains(term)) {
                score += 1.0;
            }
        }

        return score;
    }

    public List<String> getSections() {
        return documentChunks.stream()
                .map(c -> c.section)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    public static class DocumentChunk {
        public final String section;
        public final String content;

        public DocumentChunk(String section, String content) {
            this.section = section;
            this.content = content;
        }
    }

    public static class RetrievedDocument {
        public final String section;
        public final String content;
        public final double relevanceScore;

        public RetrievedDocument(String section, String content, double relevanceScore) {
            this.section = section;
            this.content = content;
            this.relevanceScore = Math.round(relevanceScore * 100.0) / 100.0;
        }
    }
}
