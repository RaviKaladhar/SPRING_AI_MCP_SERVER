package com.project.springAI.evaluator;
import java.util.regex.Pattern;

public class RetrieveCricketHistoryEvaluator implements MCPToolOutputValidator {
    private static final int MAX_EXECUTION_TIME_MS = 5000;
    
    @Override
    public ValidationResult validateSemanticCorrectness(String output) {
        long startTime = System.currentTimeMillis();
        if (output == null || output.isBlank()) {
            return ValidationResult.failure("Output is null or empty", System.currentTimeMillis() - startTime);
        }
        boolean hasCricketKeywords = output.toLowerCase().contains("cricket") || output.toLowerCase().contains("match");
        if (!hasCricketKeywords) {
            return ValidationResult.failure("Output lacks cricket-related keywords", System.currentTimeMillis() - startTime);
        }
        int score = 50 + (output.length() > 100 ? 15 : 0) + (output.contains(",") ? 10 : 0);
        return ValidationResult.success(Math.min(score, 100), "Cricket history retrieved successfully", System.currentTimeMillis() - startTime);
    }
    @Override
    public boolean validateOutputFormat(String output) {
        return output != null && (output.contains(",") || output.contains("\n") || output.length() > 10);
    }
    @Override
    public boolean validateCompleteness(String output) {
        return output != null && output.length() >= 20;
    }
    @Override
    public boolean validateExecutionTime(long executionTimeMs) {
        return executionTimeMs <= MAX_EXECUTION_TIME_MS;
    }
}
