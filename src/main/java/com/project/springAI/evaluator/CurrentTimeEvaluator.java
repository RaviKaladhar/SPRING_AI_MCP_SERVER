package com.project.springAI.evaluator;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class CurrentTimeEvaluator implements MCPToolOutputValidator {
    private static final int MAX_EXECUTION_TIME_MS = 5000;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    
    @Override
    public ValidationResult validateSemanticCorrectness(String output) {
        long startTime = System.currentTimeMillis();
        if (output == null || output.isBlank()) {
            return ValidationResult.failure("Output is null or empty", System.currentTimeMillis() - startTime);
        }
        try {
            LocalDateTime.parse(output, FORMATTER);
            return ValidationResult.success(95, "Valid time format: " + output, System.currentTimeMillis() - startTime);
        } catch (DateTimeParseException e) {
            return ValidationResult.failure("Invalid time format: " + e.getMessage(), System.currentTimeMillis() - startTime);
        }
    }
    @Override
    public boolean validateOutputFormat(String output) {
        if (output == null) return false;
        try { LocalDateTime.parse(output, FORMATTER); return true; } catch (DateTimeParseException e) { return false; }
    }
    @Override
    public boolean validateCompleteness(String output) {
        return validateOutputFormat(output);
    }
    @Override
    public boolean validateExecutionTime(long executionTimeMs) {
        return executionTimeMs <= MAX_EXECUTION_TIME_MS;
    }
}
