package com.project.springAI.evaluator;

public class TicketSummaryEvaluator implements MCPToolOutputValidator {
    private static final int MAX_EXECUTION_TIME_MS = 10000;
    private static final String[] REQUIRED_FIELDS = {"Issue", "Status", "Severity"};
    
    @Override
    public ValidationResult validateSemanticCorrectness(String output) {
        long startTime = System.currentTimeMillis();
        if (output == null || output.isBlank()) {
            return ValidationResult.failure("Output is null or empty", System.currentTimeMillis() - startTime);
        }
        int foundCount = 0;
        for (String field : REQUIRED_FIELDS) {
            if (output.contains(field)) foundCount++;
        }
        int score = (foundCount * 100) / REQUIRED_FIELDS.length;
        if (score < 50) {
            return ValidationResult.failure("Missing required fields", System.currentTimeMillis() - startTime);
        }
        return ValidationResult.success(score, "Ticket summary valid", System.currentTimeMillis() - startTime);
    }
    @Override
    public boolean validateOutputFormat(String output) {
        return output != null && (output.contains(":") || output.contains(","));
    }
    @Override
    public boolean validateCompleteness(String output) {
        if (output == null) return false;
        int foundCount = 0;
        for (String field : REQUIRED_FIELDS) {
            if (output.contains(field)) foundCount++;
        }
        return foundCount >= 2;
    }
    @Override
    public boolean validateExecutionTime(long executionTimeMs) {
        return executionTimeMs <= MAX_EXECUTION_TIME_MS;
    }
}
