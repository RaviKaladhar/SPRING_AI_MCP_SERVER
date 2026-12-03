package com.project.springAI;

import com.project.springAI.evaluator.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("MCP Tool Output Evaluators")
class EvaluatorsTest {
    
    @Test
    @DisplayName("Cricket evaluator validates cricket content")
    void testCricketEvaluator() {
        RetrieveCricketHistoryEvaluator evaluator = new RetrieveCricketHistoryEvaluator();
        String longCricketData = "Cricket match data for India vs Pakistan, team scores runs in a detailed match history with multiple entries.";
        ValidationResult result = evaluator.validateSemanticCorrectness(longCricketData);
        assertTrue(result.score() > 50);
    }
    
    @Test
    @DisplayName("Cricket evaluator rejects non-cricket content")
    void testCricketEvaluatorRejects() {
        RetrieveCricketHistoryEvaluator evaluator = new RetrieveCricketHistoryEvaluator();
        ValidationResult result = evaluator.validateSemanticCorrectness("Tennis game between two players");
        assertFalse(result.passed());
    }
    
    @Test
    @DisplayName("Date evaluator validates ISO date format")
    void testDateEvaluator() {
        CurrentDateEvaluator evaluator = new CurrentDateEvaluator();
        ValidationResult result = evaluator.validateSemanticCorrectness("2024-12-03");
        assertTrue(result.passed());
    }
    
    @Test
    @DisplayName("Time evaluator validates ISO time format")
    void testTimeEvaluator() {
        CurrentTimeEvaluator evaluator = new CurrentTimeEvaluator();
        ValidationResult result = evaluator.validateSemanticCorrectness("2024-12-03T13:45:30");
        assertTrue(result.passed());
    }
    
    @Test
    @DisplayName("Ticket summary evaluator validates ticket fields")
    void testTicketSummaryEvaluator() {
        TicketSummaryEvaluator evaluator = new TicketSummaryEvaluator();
        ValidationResult result = evaluator.validateSemanticCorrectness("Issue: Connectivity Problem, Status: OPEN, Severity: MEDIUM");
        assertTrue(result.score() >= 50);
    }
    
    @Test
    @DisplayName("Create ticket evaluator validates ticket creation output")
    void testCreateTicketEvaluator() {
        CreateTicketEvaluator evaluator = new CreateTicketEvaluator();
        ValidationResult result = evaluator.validateSemanticCorrectness("Created ticket for user with ID: 12345");
        assertTrue(result.passed());
    }
}
