package com.project.springAI.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoUploadResponse {
    private String videoId;
    private String fileName;
    private String status;
    private String message;
}
