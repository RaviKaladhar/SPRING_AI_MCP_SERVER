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
public class VideoChatResponse {
    private String answer;
    private List<TimestampCitation> citations;
    private Integer chunksUsed;
    private String conversationId;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TimestampCitation {
        private String timestamp;
        private Integer startSeconds;
        private Integer endSeconds;
        private String text;
    }
}
