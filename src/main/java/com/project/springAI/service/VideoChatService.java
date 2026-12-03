package com.project.springAI.service;

import com.project.springAI.dto.VideoChatResponse;
import com.project.springAI.dto.VideoChatResponse.TimestampCitation;
import com.project.springAI.entity.VideoFile;
import com.project.springAI.repository.VideoFileRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
public class VideoChatService {
    
    private final VectorStore vectorStore;
    private final ChatClient chatClient;
    private final VideoFileRepository videoFileRepository;
    private final Pattern timestampPattern = Pattern.compile("\\[(\\d{1,2}):(\\d{2})\\]");

    @Autowired
    public VideoChatService(VectorStore vectorStore, ChatClient chatClient, VideoFileRepository videoFileRepository) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClient;
        this.videoFileRepository = videoFileRepository;
    }

    public VideoChatResponse answerQuestion(String videoId, String question, Integer maxContextChunks) {
        VideoFile videoFile = videoFileRepository.findById(videoId)
            .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));
        
        if (videoFile.getStatus() != VideoFile.VideoStatus.READY) {
            throw new RuntimeException("Video not ready for queries. Status: " + videoFile.getStatus());
        }
        
        int limit = maxContextChunks != null ? maxContextChunks : 5;
        
        List<Document> relevantChunks = retrieveRelevantChunks(videoId, question, limit);
        
        if (relevantChunks.isEmpty()) {
            return VideoChatResponse.builder()
                .answer("I couldn't find relevant information in the video to answer your question.")
                .citations(new ArrayList<>())
                .chunksUsed(0)
                .build();
        }
        
        String context = buildContextFromChunks(relevantChunks);
        String answer = generateAnswer(question, context);
        
        List<TimestampCitation> citations = extractCitations(answer, relevantChunks);
        
        return VideoChatResponse.builder()
            .answer(answer)
            .citations(citations)
            .chunksUsed(relevantChunks.size())
            .build();
    }

    private List<Document> retrieveRelevantChunks(String videoId, String question, int limit) {
        List<Document> allResults = vectorStore.similaritySearch(question);
        
        List<Document> filtered = allResults.stream()
            .filter(doc -> videoId.equals(doc.getMetadata().get("videoId")))
            .limit(limit)
            .collect(Collectors.toList());
        
        log.info("Retrieved {} relevant chunks for video {} from {} total results", 
            filtered.size(), videoId, allResults.size());
        
        return filtered;
    }

    private String buildContextFromChunks(List<Document> chunks) {
        StringBuilder context = new StringBuilder();
        context.append("Based on the following video transcript segments:\n\n");
        
        for (Document chunk : chunks) {
            String timestamp = (String) chunk.getMetadata().get("timestamp");
            int startTime = (int) chunk.getMetadata().get("startTime");
            int endTime = (int) chunk.getMetadata().get("endTime");
            
            context.append(String.format("[%s - %s] %s\n\n",
                formatTimestamp(startTime),
                formatTimestamp(endTime),
                chunk.getText()));
        }
        
        return context.toString();
    }

    private String generateAnswer(String question, String context) {
        String systemPrompt = """
            You are a helpful assistant analyzing video transcripts.
            When answering questions:
            1. Answer strictly based on the provided transcript segments
            2. Cite exact timestamps in [MM:SS] format when referencing specific parts
            3. If information is not in the transcript, clearly state that
            4. Keep answers concise but complete
            5. If multiple timestamps are relevant, cite all of them
            """;
        
        String userPrompt = String.format("""
            %s
            
            User Question: %s
            
            Please answer the question based only on the transcript segments above.
            """, context, question);
        
        try {
            String answer = chatClient.prompt(userPrompt).call().content();
            return answer;
        } catch (Exception e) {
            log.error("Error generating answer: {}", e.getMessage(), e);
            return "Sorry, I encountered an error processing your question. Please try again.";
        }
    }

    private List<TimestampCitation> extractCitations(String answer, List<Document> sourceChunks) {
        List<TimestampCitation> citations = new ArrayList<>();
        Matcher matcher = timestampPattern.matcher(answer);
        
        Set<String> seenTimestamps = new HashSet<>();
        
        while (matcher.find()) {
            String minutes = matcher.group(1);
            String seconds = matcher.group(2);
            String timestamp = String.format("%02d:%02d", Integer.parseInt(minutes), Integer.parseInt(seconds));
            
            if (seenTimestamps.add(timestamp)) {
                int totalSeconds = Integer.parseInt(minutes) * 60 + Integer.parseInt(seconds);
                
                Document matchingChunk = findChunkByTimestamp(sourceChunks, totalSeconds);
                if (matchingChunk != null) {
                    int startTime = (int) matchingChunk.getMetadata().get("startTime");
                    int endTime = (int) matchingChunk.getMetadata().get("endTime");
                    
                    citations.add(TimestampCitation.builder()
                        .timestamp(timestamp)
                        .startSeconds(startTime)
                        .endSeconds(endTime)
                        .text(matchingChunk.getText())
                        .build());
                }
            }
        }
        
        return citations;
    }

    private Document findChunkByTimestamp(List<Document> chunks, int targetSeconds) {
        return chunks.stream()
            .filter(doc -> {
                int startTime = (int) doc.getMetadata().get("startTime");
                int endTime = (int) doc.getMetadata().get("endTime");
                return targetSeconds >= startTime && targetSeconds <= endTime;
            })
            .findFirst()
            .orElse(null);
    }

    private String formatTimestamp(int seconds) {
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%02d:%02d", minutes, secs);
    }
}
