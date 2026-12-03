package com.project.springAI.controller;

import com.project.springAI.dto.VideoChatRequest;
import com.project.springAI.dto.VideoChatResponse;
import com.project.springAI.dto.VideoStatusResponse;
import com.project.springAI.dto.VideoUploadResponse;
import com.project.springAI.entity.VideoFile;
import com.project.springAI.repository.VideoFileRepository;
import com.project.springAI.service.VideoIngestionService;
import com.project.springAI.service.VideoChatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v2/videos")
public class VideoController {

    @Value("${video.upload.dir:./uploads}")
    private String uploadDir;

    private final VideoIngestionService videoIngestionService;
    private final VideoChatService videoChatService;
    private final VideoFileRepository videoFileRepository;

    @Autowired
    public VideoController(VideoIngestionService videoIngestionService,
                          VideoChatService videoChatService,
                          VideoFileRepository videoFileRepository) {
        this.videoIngestionService = videoIngestionService;
        this.videoChatService = videoChatService;
        this.videoFileRepository = videoFileRepository;
    }

    @PostMapping("/upload")
    public ResponseEntity<VideoUploadResponse> uploadVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "collectionName", defaultValue = "default") String collectionName) {
        
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(VideoUploadResponse.builder()
                        .message("File is empty")
                        .status("ERROR")
                        .build());
            }

            String videoId = UUID.randomUUID().toString();
            String fileName = file.getOriginalFilename();
            Path uploadPath = Paths.get(uploadDir, videoId);
            
            Files.createDirectories(uploadPath);
            
            Path filePath = uploadPath.resolve(fileName);
            Files.write(filePath, file.getBytes());
            
            VideoFile videoFile = videoIngestionService.createVideoRecord(
                videoId, fileName, file.getSize(), collectionName);
            
            videoIngestionService.processVideoAsync(videoId);
            
            log.info("Video uploaded successfully: {} ({})", videoId, fileName);
            
            return ResponseEntity.accepted()
                .body(VideoUploadResponse.builder()
                    .videoId(videoId)
                    .fileName(fileName)
                    .status("PROCESSING")
                    .message("Video uploaded. Processing has started.")
                    .build());
                    
        } catch (Exception e) {
            log.error("Error uploading video: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(VideoUploadResponse.builder()
                    .message("Upload failed: " + e.getMessage())
                    .status("ERROR")
                    .build());
        }
    }

    @GetMapping("/{videoId}/status")
    public ResponseEntity<VideoStatusResponse> getVideoStatus(@PathVariable String videoId) {
        try {
            VideoFile videoFile = videoFileRepository.findById(videoId)
                .orElse(null);
            
            if (videoFile == null) {
                return ResponseEntity.notFound().build();
            }

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            
            VideoStatusResponse response = VideoStatusResponse.builder()
                .videoId(videoFile.getId())
                .fileName(videoFile.getFileName())
                .status(videoFile.getStatus().toString())
                .totalSegments(videoFile.getTotalSegments())
                .fileSizeBytes(videoFile.getFileSizeBytes())
                .uploadedAt(videoFile.getUploadedAt().format(formatter))
                .processedAt(videoFile.getProcessedAt() != null ? 
                    videoFile.getProcessedAt().format(formatter) : null)
                .errorMessage(videoFile.getErrorMessage())
                .build();
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Error getting video status: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/{videoId}/chat")
    public ResponseEntity<VideoChatResponse> askQuestion(
            @PathVariable String videoId,
            @RequestBody VideoChatRequest request) {
        
        try {
            if (request.getQuestion() == null || request.getQuestion().trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            VideoChatResponse response = videoChatService.answerQuestion(
                videoId,
                request.getQuestion(),
                request.getMaxContextChunks());
            
            return ResponseEntity.ok(response);
            
        } catch (RuntimeException e) {
            log.error("Error answering question: {}", e.getMessage());
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error processing chat request: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{videoId}/stream")
    public ResponseEntity<byte[]> streamVideo(@PathVariable String videoId) {
        try {
            VideoFile videoFile = videoFileRepository.findById(videoId)
                .orElse(null);
            
            if (videoFile == null) {
                return ResponseEntity.notFound().build();
            }

            Path videoPath = Paths.get(videoFile.getFilePath());
            if (!Files.exists(videoPath)) {
                return ResponseEntity.notFound().build();
            }

            byte[] videoBytes = Files.readAllBytes(videoPath);
            
            return ResponseEntity.ok()
                .header("Content-Type", "video/mp4")
                .header("Content-Length", String.valueOf(videoBytes.length))
                .body(videoBytes);
                
        } catch (Exception e) {
            log.error("Error streaming video: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
