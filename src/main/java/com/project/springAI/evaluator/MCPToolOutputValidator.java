package com.project.springAI.evaluator;

public interface MCPToolOutputValidator {
    ValidationResult validateSemanticCorrectness(String output);
    boolean validateOutputFormat(String output);
    boolean validateCompleteness(String output);
    boolean validateExecutionTime(long executionTimeMs);
}
