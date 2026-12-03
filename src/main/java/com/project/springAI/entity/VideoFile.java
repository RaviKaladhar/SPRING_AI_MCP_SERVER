package com.project.springAI.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "video_files")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoFile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String filePath;

    @Column(nullable = false)
    private Long fileSizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VideoStatus status;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    private LocalDateTime processedAt;

    private String transcriptPath;

    private Integer totalSegments;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false)
    private String collectionName;

    public enum VideoStatus {
        UPLOADING,
        UPLOADED,
        PROCESSING,
        TRANSCRIBING,
        VECTORIZING,
        READY,
        FAILED
    }
}
