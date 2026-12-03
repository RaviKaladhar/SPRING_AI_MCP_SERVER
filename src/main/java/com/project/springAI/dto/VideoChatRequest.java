package com.project.springAI.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoChatRequest {
    private String question;
    private String conversationId;
    private Integer maxContextChunks;
}
