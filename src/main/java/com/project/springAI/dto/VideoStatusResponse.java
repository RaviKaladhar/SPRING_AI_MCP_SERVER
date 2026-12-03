package com.project.springAI.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoStatusResponse {
    private String videoId;
    private String fileName;
    private String status;
    private Integer totalSegments;
    private Long fileSizeBytes;
    private String uploadedAt;
    private String processedAt;
    private String errorMessage;
}
