package com.project.springAI.evaluator;

public record ValidationResult(int score, String feedback, boolean passed, long executionTimeMs) {
    public static ValidationResult success(int score, String feedback, long executionTimeMs) {
        return new ValidationResult(score, feedback, score >= 80, executionTimeMs);
    }
    public static ValidationResult failure(String feedback, long executionTimeMs) {
        return new ValidationResult(0, feedback, false, executionTimeMs);
    }
}
