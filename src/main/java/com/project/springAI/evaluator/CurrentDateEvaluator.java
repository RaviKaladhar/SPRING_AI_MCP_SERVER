package com.project.springAI.evaluator;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class CurrentDateEvaluator implements MCPToolOutputValidator {
    private static final int MAX_EXECUTION_TIME_MS = 15000;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    
    @Override
    public ValidationResult validateSemanticCorrectness(String output) {
        long startTime = System.currentTimeMillis();
        if (output == null || output.isBlank()) {
            return ValidationResult.failure("Output is null or empty", System.currentTimeMillis() - startTime);
        }
        try {
            LocalDate.parse(output, FORMATTER);
            return ValidationResult.success(95, "Valid date format: " + output, System.currentTimeMillis() - startTime);
        } catch (DateTimeParseException e) {
            return ValidationResult.failure("Invalid date format: " + e.getMessage(), System.currentTimeMillis() - startTime);
        }
    }
    @Override
    public boolean validateOutputFormat(String output) {
        if (output == null) return false;
        try { LocalDate.parse(output, FORMATTER); return true; } catch (DateTimeParseException e) { return false; }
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
