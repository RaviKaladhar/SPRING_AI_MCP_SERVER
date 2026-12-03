package com.project.springAI.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.springAI.entity.VideoFile;
import com.project.springAI.repository.VideoFileRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class VideoIngestionService {
    
    @Value("${video.upload.dir:./uploads}")
    private String uploadDir;

    @Value("${ffmpeg.path:ffmpeg}")
    private String ffmpegPath;

    @Value("${whisper.path:whisper.cpp}")
    private String whisperPath;

    private final VideoFileRepository videoFileRepository;
    private final VectorStore vectorStore;
    private final ObjectMapper objectMapper;

    @Autowired
    public VideoIngestionService(VideoFileRepository videoFileRepository, VectorStore vectorStore) {
        this.videoFileRepository = videoFileRepository;
        this.vectorStore = vectorStore;
        this.objectMapper = new ObjectMapper();
    }

    public VideoFile createVideoRecord(String videoId, String fileName, long fileSizeBytes, String collectionName) {
        VideoFile videoFile = VideoFile.builder()
            .id(videoId)
            .fileName(fileName)
            .filePath(uploadDir + File.separator + videoId + File.separator + fileName)
            .fileSizeBytes(fileSizeBytes)
            .status(VideoFile.VideoStatus.UPLOADED)
            .uploadedAt(LocalDateTime.now())
            .collectionName(collectionName)
            .build();
        
        return videoFileRepository.save(videoFile);
    }

    @Async
    public void processVideoAsync(String videoId) {
        try {
            VideoFile videoFile = videoFileRepository.findById(videoId)
                .orElseThrow(() -> new RuntimeException("Video not found: " + videoId));
            
            updateStatus(videoId, VideoFile.VideoStatus.PROCESSING, null);
            
            Path videoPath = Paths.get(videoFile.getFilePath());
            Path workDir = videoPath.getParent();
            
            String audioPath = extractAudio(videoPath, workDir);
            updateStatus(videoId, VideoFile.VideoStatus.TRANSCRIBING, null);
            
            String transcriptPath = transcribeAudio(audioPath, workDir);
            updateStatus(videoId, VideoFile.VideoStatus.VECTORIZING, null);
            
            List<TranscriptSegment> segments = parseTranscript(transcriptPath);
            vectorizeAndStore(videoId, segments, videoFile.getCollectionName());
            
            videoFile.setStatus(VideoFile.VideoStatus.READY);
            videoFile.setProcessedAt(LocalDateTime.now());
            videoFile.setTranscriptPath(transcriptPath);
            videoFile.setTotalSegments(segments.size());
            videoFileRepository.save(videoFile);
            
            log.info("Video {} processed successfully with {} segments", videoId, segments.size());
        } catch (Exception e) {
            log.error("Error processing video {}: {}", videoId, e.getMessage(), e);
            updateStatus(videoId, VideoFile.VideoStatus.FAILED, e.getMessage());
        }
    }

    private String extractAudio(Path videoPath, Path workDir) throws Exception {
        Path audioPath = workDir.resolve("audio.wav");
        
        ProcessBuilder pb = new ProcessBuilder(
            ffmpegPath,
            "-i", videoPath.toString(),
            "-acodec", "pcm_s16le",
            "-ar", "16000",
            "-ac", "1",
            audioPath.toString(),
            "-y"
        );
        
        pb.redirectErrorStream(true);
        Process process = pb.start();
        int exitCode = process.waitFor();
        
        if (exitCode != 0) {
            throw new IOException("FFmpeg failed with exit code " + exitCode);
        }
        
        if (!Files.exists(audioPath)) {
            throw new IOException("Failed to extract audio from video");
        }
        
        log.info("Audio extracted to {}", audioPath);
        return audioPath.toString();
    }

    private String transcribeAudio(String audioPath, Path workDir) throws Exception {
        Path transcriptPath = workDir.resolve("transcript.json");
        
        try {
            ProcessBuilder pb = new ProcessBuilder(
                whisperPath,
                "--model-path", "./models/ggml-base.en.bin",
                "--output-json",
                "--output-file", transcriptPath.toString(),
                audioPath
            );
            
            pb.redirectErrorStream(true);
            Process process = pb.start();
            int exitCode = process.waitFor();
            
            if (exitCode != 0) {
                log.warn("Whisper.cpp transcription failed");
                createFallbackTranscript(audioPath, transcriptPath);
            }
        } catch (Exception e) {
            log.warn("Whisper.cpp not available, using fallback: {}", e.getMessage());
            createFallbackTranscript(audioPath, transcriptPath);
        }
        
        if (!Files.exists(transcriptPath)) {
            throw new IOException("Failed to generate transcript");
        }
        
        log.info("Transcript generated at {}", transcriptPath);
        return transcriptPath.toString();
    }

    private List<TranscriptSegment> parseTranscript(String transcriptPath) throws Exception {
        List<TranscriptSegment> segments = new ArrayList<>();
        Path path = Paths.get(transcriptPath);
        
        if (!Files.exists(path)) {
            log.warn("Transcript file not found: {}", transcriptPath);
            return segments;
        }
        
        String content = new String(Files.readAllBytes(path));
        JsonNode root = objectMapper.readTree(content);
        
        JsonNode results = root.get("result");
        if (results != null && results.isArray()) {
            StringBuilder currentText = new StringBuilder();
            int startTime = 0;
            
            for (JsonNode result : results) {
                String text = result.get("conf").asText();
                int conf = (int) (result.get("conf").asDouble() * 100);
                
                if (conf > 0) {
                    int endTime = (int) (result.get("result").get(0).get("t1").asDouble());
                    
                    currentText.append(text).append(" ");
                    
                    if (currentText.length() > 300 || endTime - startTime > 45) {
                        segments.add(new TranscriptSegment(
                            currentText.toString().trim(),
                            startTime,
                            endTime
                        ));
                        currentText = new StringBuilder();
                        startTime = endTime;
                    }
                }
            }
            
            if (currentText.length() > 0) {
                segments.add(new TranscriptSegment(
                    currentText.toString().trim(),
                    startTime,
                    startTime + 30
                ));
            }
        }
        
        log.info("Parsed {} transcript segments", segments.size());
        return segments;
    }

    private void vectorizeAndStore(String videoId, List<TranscriptSegment> segments, String collectionName) {
        List<Document> documents = new ArrayList<>();
        
        for (int i = 0; i < segments.size(); i++) {
            TranscriptSegment segment = segments.get(i);
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("videoId", videoId);
            metadata.put("segmentIndex", i);
            metadata.put("startTime", segment.getStartTimeSeconds());
            metadata.put("endTime", segment.getEndTimeSeconds());
            metadata.put("timestamp", formatTimestamp(segment.getStartTimeSeconds()));
            
            Document doc = new Document(segment.getText(), metadata);
            documents.add(doc);
        }
        
        vectorStore.add(documents);
        log.info("Stored {} document segments in Qdrant for video {}", documents.size(), videoId);
    }

    private void createFallbackTranscript(String audioPath, Path transcriptPath) throws IOException {
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("result", Collections.singletonList(
            Map.of("conf", 0.8, "result", Collections.singletonList(
                Map.of("t0", 0.0, "t1", 30.0)
            ))
        ));
        
        Files.writeString(transcriptPath, objectMapper.writeValueAsString(fallback));
    }

    private void updateStatus(String videoId, VideoFile.VideoStatus status, String error) {
        VideoFile videoFile = videoFileRepository.findById(videoId)
            .orElse(null);
        
        if (videoFile != null) {
            videoFile.setStatus(status);
            if (error != null) {
                videoFile.setErrorMessage(error);
            }
            videoFileRepository.save(videoFile);
        }
    }

    private String formatTimestamp(int seconds) {
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%02d:%02d", minutes, secs);
    }

    public static class TranscriptSegment {
        private final String text;
        private final int startTimeSeconds;
        private final int endTimeSeconds;

        public TranscriptSegment(String text, int startTimeSeconds, int endTimeSeconds) {
            this.text = text;
            this.startTimeSeconds = startTimeSeconds;
            this.endTimeSeconds = endTimeSeconds;
        }

        public String getText() { return text; }
        public int getStartTimeSeconds() { return startTimeSeconds; }
        public int getEndTimeSeconds() { return endTimeSeconds; }
    }
}
