package com.project.springAI.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.mcp.annotation.McpMeta;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class VideoIngestionMcpTools {
    private enum Failure { UPLOAD_UNREADABLE, MODEL_UNAVAILABLE, AUDIO_EXTRACTION_FAILED,
        TRANSCRIPTION_FAILED, NO_SPEECH, INDEXING_FAILED, INTERRUPTED }

    private static final Logger log = LoggerFactory.getLogger(VideoIngestionMcpTools.class);
    private final VectorStore vectorStore;
    private final JsonMapper json;
    private final Path storage;
    private final String ffmpeg;
    private final String whisper;
    private final Path model;
    private final int timeout;

    public VideoIngestionMcpTools(VectorStore vectorStore, JsonMapper json,
            @Value("${video.storage.path}") Path storage,
            @Value("${video.ffmpeg.executable}") String ffmpeg,
            @Value("${video.whisper.executable}") String whisper,
            @Value("${video.whisper.model}") Path model,
            @Value("${video.process-timeout-seconds}") int timeout) {
        this.vectorStore = vectorStore;
        this.json = json;
        this.storage = storage;
        this.ffmpeg = ffmpeg;
        this.whisper = whisper;
        this.model = model;
        if (timeout < 1) throw new IllegalArgumentException("Process timeout must be positive");
        this.timeout = timeout;
    }

    @Tool(description = "Transcribe a video from shared upload storage and index its timestamped transcript")
    public String ingestVideo(@ToolParam(description = "Unique video identifier") String videoId,
            @ToolParam(description = "Uploaded video's path inside shared storage") String filePath) {
        Path work = null;
        Failure failure = Failure.UPLOAD_UNREADABLE;
        try {
            validateVideoId(videoId);
            Path root = Files.createDirectories(storage).toRealPath();
            Path video = root.resolve(filePath).toRealPath();
            if (!video.startsWith(root) || !Files.isRegularFile(video) || !Files.isReadable(video))
                throw new IOException("Video must be a readable file inside shared upload storage");
            failure = Failure.MODEL_UNAVAILABLE;
            if (!Files.isRegularFile(model) || !Files.isReadable(model))
                throw new IOException("Configure video.whisper.model with a readable GGML model file");
            failure = Failure.AUDIO_EXTRACTION_FAILED;
            work = Files.createTempDirectory(root, ".ingest-");
            Path wav = work.resolve("audio.wav");
            run(work, ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error",
                    "-protocol_whitelist", "file", "-format_whitelist", "mov,matroska,webm,avi,mpeg,mpegts,flv,asf,ogg",
                    "-i", video.toString(), "-map", "0:a:0", "-vn", "-ar", "16000", "-ac", "1",
                    "-c:a", "pcm_s16le", wav.toString());
            if (!Files.isRegularFile(wav) || Files.size(wav) == 0) throw new IOException("FFmpeg produced no audio");
            Path prefix = work.resolve("transcript");
            failure = Failure.TRANSCRIPTION_FAILED;
            run(work, whisper, "-m", model.toString(), "-f", wav.toString(), "-oj", "-of", prefix.toString());
            var transcript = json.readTree(work.resolve("transcript.json").toFile());
            var chunks = TranscriptChunker.chunk(transcript);
            if (chunks.isEmpty()) return "ERROR: " + Failure.NO_SPEECH;
            failure = Failure.INDEXING_FAILED;
            List<Document> docs = new ArrayList<>();
            for (var chunk : chunks) {
                docs.add(new Document(chunk.text(), Map.of("videoId", videoId, "chunkIndex", docs.size(),
                        "startTime", chunk.start(), "endTime", chunk.end(),
                        "timestamp", TranscriptChunker.timestamp(chunk.start()), "timedText", chunk.timedText())));
            }
            vectorStore.add(docs);
            return "SUCCESS: Ingested video " + videoId + " with " + docs.size() + " chunks";
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return "ERROR: " + Failure.INTERRUPTED;
        } catch (Exception ex) {
            log.warn("Ingestion failed for video {} ({})", videoId, failure, ex);
            return "ERROR: " + failure;
        } finally {
            if (work != null) cleanup(work);
        }
    }

    @Tool(description = "Find relevant timestamped transcript segments only within the given video")
    public List<String> searchVideoTranscript(@ToolParam(description = "Video identifier") String videoId,
            @ToolParam(description = "Question or search phrase") String query) {
        validateVideoId(videoId);
        if (query == null || query.isBlank()) throw new IllegalArgumentException("Search query is required");
        var request = SearchRequest.builder().query(query).topK(5)
                .filterExpression(new FilterExpressionBuilder().eq("videoId", videoId).build()).build();
        List<String> results = new ArrayList<>();
        for (var doc : vectorStore.similaritySearch(request)) {
            if (videoId.equals(doc.getMetadata().get("videoId"))
                    && doc.getMetadata().get("startTime") instanceof Number start
                    && Double.isFinite(start.doubleValue()) && start.doubleValue() >= 0 && doc.getText() != null) {
                results.add(doc.getMetadata().get("timedText") instanceof String lines && !lines.isBlank()
                        ? lines : TranscriptChunker.timestamp(start.doubleValue()) + " " + doc.getText());
            }
        }
        return results.isEmpty() ? List.of("No matching segments found") : results;
    }

    @McpTool(description = "Search the current video's transcript for passages relevant to the query and return timestamps")
    public List<String> searchCurrentVideo(@McpToolParam(description = "Question or search phrase") String query,
                                          McpMeta meta) {
        if (meta == null || !(meta.get("videoId") instanceof String id))
            throw new IllegalArgumentException("Current video is required");
        return searchVideoTranscript(id, query);
    }

    private static void validateVideoId(String id) {
        if (id == null || !id.matches("[A-Za-z0-9_-]{1,128}")) throw new IllegalArgumentException("Invalid videoId");
    }

    private void run(Path work, String... command) throws IOException, InterruptedException {
        Path output = work.resolve("process.log");
        var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            process.getOutputStream().close();
            if (!process.waitFor(timeout, TimeUnit.SECONDS)) throw new IOException(command[0] + " timed out");
            if (process.exitValue() != 0) {
                try (var file = new RandomAccessFile(output.toFile(), "r")) {
                    byte[] tail = new byte[(int) Math.min(file.length(), 2048)];
                    file.seek(file.length() - tail.length);
                    file.readFully(tail);
                    log.warn("{} diagnostics: {}", command[0], new String(tail, StandardCharsets.UTF_8));
                }
                throw new IOException(command[0] + " exited with code " + process.exitValue());
            }
        } finally {
            if (process.isAlive()) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            }
        }
    }

    private static void cleanup(Path work) {
        try (var files = Files.walk(work)) {
            for (var path : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Unable to clean ingestion workspace {}", work, ex);
        }
    }
}
