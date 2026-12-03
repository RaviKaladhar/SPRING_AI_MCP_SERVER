package com.project.springAI.service;

import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Cricket RAG (Retrieval-Augmented Generation) Service
 * 
 * Demonstrates RAG pattern for grounding AI responses in factual cricket data.
 * In production, this would use:
 * - Vector embeddings (OpenAI, Ollama embeddings)
 * - Vector database (Chroma, Pinecone)
 * - Semantic similarity search
 * 
 * Currently uses keyword/fuzzy matching. Upgrade path:
 * 1. Add Chroma vector store dependency
 * 2. Embed cricket knowledge base documents
 * 3. Use vectorStore.similaritySearch() for semantic retrieval
 * 4. Combine multiple documents for comprehensive context
 */
@Service
public class CricketRAGService {
    
    // Sample cricket knowledge base - in production this would be populated from PDF/database
    private final List<String> cricketKnowledgeBase = List.of(
            "IPL 2024: Mumbai Indians defeated Delhi Capitals in final by 6 wickets. The match was played in Mumbai on June 2, 2024.",
            "T20 World Cup 2024: India won against Australia in semi-final by 6 runs. This was a thrilling encounter at the MCG.",
            "Test Series 2024: England beat India in first test by 28 runs. The match was held at Lord's Cricket Ground.",
            "ODI Series 2024: Pakistan won against West Indies by 50 runs in a high-scoring encounter.",
            "County Cricket 2024: Yorkshire won the championship for the third consecutive time.",
            "Big Bash 2024: Melbourne Stars reached the finals after defeating Sydney Sixers.",
            "CPL 2024: Barbados Royals won the tournament by defeating Jamaica Tallawahs.",
            "Cricket Rules: A batsman is out if bowled, leg before wicket (LBW), caught, or run out.",
            "T20 Format: T20 matches consist of 20 overs per side, each over containing 6 deliveries.",
            "Cricket Batting: The objective is to score runs by hitting the ball and running between wickets."
    );
    
    /**
     * Retrieve cricket context via semantic search
     * 
     * @param query Search query
     * @param topK Number of results to retrieve
     * @return List of relevant cricket facts
     */
    public List<String> retrieveCricketContext(String query, int topK) {
        // Current implementation: keyword matching
        // Production implementation: vector similarity search
        String lowerQuery = query.toLowerCase();
        return cricketKnowledgeBase.stream()
                .filter(doc -> doc.toLowerCase().contains(lowerQuery) || 
                              lowerQuery.contains("cricket") || 
                              lowerQuery.contains("match") ||
                              lowerQuery.contains("history"))
                .limit(topK)
                .collect(Collectors.toList());
    }
    
    /**
     * Get all cricket facts from knowledge base
     */
    public List<String> getAllCricketFacts() {
        return new java.util.ArrayList<>(cricketKnowledgeBase);
    }
    
    /**
     * Get formatted cricket context for a specific topic
     */
    public String getCricketContext(String topic) {
        return retrieveCricketContext(topic, 3).stream()
                .collect(Collectors.joining("\n"));
    }
}

