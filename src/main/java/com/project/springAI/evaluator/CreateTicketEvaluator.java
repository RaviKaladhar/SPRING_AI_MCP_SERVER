package com.project.springAI.evaluator;

public class CreateTicketEvaluator implements MCPToolOutputValidator {
    private static final int MAX_EXECUTION_TIME_MS = 15000;
    
    @Override
    public ValidationResult validateSemanticCorrectness(String output) {
        long startTime = System.currentTimeMillis();
        if (output == null || output.isBlank()) {
            return ValidationResult.failure("Output is null or empty", System.currentTimeMillis() - startTime);
        }
        int score = 70;
        if (output.toLowerCase().contains("created") || output.toLowerCase().contains("success")) {
            score += 15;
        }
        if (output.toLowerCase().contains("ticket")) {
            score += 10;
        }
        return ValidationResult.success(Math.min(score, 100), "Ticket creation completed", System.currentTimeMillis() - startTime);
    }
    @Override
    public boolean validateOutputFormat(String output) {
        return output != null;
    }
    @Override
    public boolean validateCompleteness(String output) {
        return output != null && output.length() >= 5;
    }
    @Override
    public boolean validateExecutionTime(long executionTimeMs) {
        return executionTimeMs <= MAX_EXECUTION_TIME_MS;
    }
}
