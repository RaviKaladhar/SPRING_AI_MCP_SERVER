package com.project.springAI.service;

import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CricketRAGService {
    
    private final List<String> cricketKnowledgeBase = List.of(
            "IPL 2024: Mumbai Indians defeated Delhi Capitals in final by 6 wickets.",
            "T20 World Cup 2024: India won against Australia in semi-final by 6 runs.",
            "Test Series 2024: England beat India in first test by 28 runs.",
            "ODI Series 2024: Pakistan won against West Indies by 50 runs.",
            "County Cricket 2024: Yorkshire won the championship.",
            "Big Bash 2024: Melbourne Stars reached the finals.",
            "CPL 2024: Barbados Royals won the tournament.",
            "Cricket Rules: A batsman is out if bowled, LBW, caught, or run out.",
            "T20 Format: 20 overs per side, 6 deliveries per over.",
            "Cricket Batting: Score runs by hitting the ball and running between wickets."
    );
    
    public List<String> retrieveCricketContext(String query, int topK) {
        String lowerQuery = query.toLowerCase();
        return cricketKnowledgeBase.stream()
                .filter(doc -> doc.toLowerCase().contains(lowerQuery) || 
                              lowerQuery.contains("cricket") || 
                              lowerQuery.contains("match"))
                .limit(topK)
                .collect(Collectors.toList());
    }
    
    public List<String> getAllCricketFacts() {
        return new java.util.ArrayList<>(cricketKnowledgeBase);
    }
    
    public String getCricketContext(String topic) {
        return retrieveCricketContext(topic, 3).stream()
                .collect(Collectors.joining("\n"));
    }
}

