package com.project.springAI.config;

import org.springframework.context.annotation.Configuration;

/**
 * Vector Store Configuration
 * 
 * This configuration supports RAG (Retrieval-Augmented Generation) pattern.
 * In production, this would integrate with:
 * - Chroma Vector Database
 * - Pinecone
 * - Milvus
 * - PostgreSQL with pgvector
 * 
 * Currently using in-memory vector search in CricketRAGService
 * Production deployment would add: spring-ai-starter-chroma or similar
 */
@Configuration
public class VectorStoreConfig {
    
    // Vector store bean configuration would go here
    // This demonstrates where RAG infrastructure would live
}

