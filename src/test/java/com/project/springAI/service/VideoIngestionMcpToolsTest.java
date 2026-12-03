package com.project.springAI.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.mcp.annotation.provider.tool.SyncMcpToolProvider;
import io.modelcontextprotocol.server.McpSyncServerExchange;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VideoIngestionMcpToolsTest {
    @TempDir Path root;
    final VectorStore store = mock(VectorStore.class);
    final JsonMapper json = JsonMapper.builder().build();

    @Test
    void modelSuppliesOnlyQueryWhileMcpMetadataSelectsVideo() {
        var tools = new VideoIngestionMcpTools(store, json, root, "ffmpeg", "whisper-cli", root, 5);
        var spec = new SyncMcpToolProvider(List.of(tools)).getToolSpecifications().getFirst();
        assertEquals("searchCurrentVideo", spec.tool().name());
        assertEquals(java.util.Set.of("query"), assertInstanceOf(Map.class, spec.tool().inputSchema().get("properties")).keySet());
        var result = spec.callHandler().apply(mock(McpSyncServerExchange.class), new McpSchema.CallToolRequest(
                "searchCurrentVideo", Map.of("query", "deadline"), Map.of("videoId", "a")));
        assertNotEquals(Boolean.TRUE, result.isError());
        var request = ArgumentCaptor.forClass(SearchRequest.class);
        verify(store).similaritySearch(request.capture());
        assertEquals(new FilterExpressionBuilder().eq("videoId", "a").build(), request.getValue().getFilterExpression());
    }

    @Test
    void filtersBeforeRankingAndRejectsCrossVideoResults() {
        var tool = new VideoIngestionMcpTools(store, json, root, "ffmpeg", "whisper-cli", root, 5);
        when(store.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
                new Document("private", Map.of("videoId", "b", "startTime", 0)),
                new Document("spoken text", Map.of("videoId", "a", "startTime", 3661.9))));
        assertEquals(List.of("[61:01] spoken text"), tool.searchVideoTranscript("a", "spoken"));
        var request = ArgumentCaptor.forClass(SearchRequest.class);
        verify(store).similaritySearch(request.capture());
        assertEquals(new FilterExpressionBuilder().eq("videoId", "a").build(), request.getValue().getFilterExpression());
        assertEquals("spoken", request.getValue().getQuery());
    }

    @Test
    void groupsByElapsedTimeWithoutCrossingGapsOrLosingLongSegments() throws IOException {
        var chunks = TranscriptChunker.chunk(json.readTree("""
                {"transcription":[
                  {"offsets":{"from":1250,"to":16000},"text":" first"},
                  {"offsets":{"from":16000,"to":32000},"text":"second "},
                  {"offsets":{"from":33000,"to":34000},"text":"third"},
                  {"offsets":{"from":90000,"to":150000},"text":"long"}]}
                """));
        assertEquals(List.of("first second", "third", "long"), chunks.stream().map(TranscriptChunker.Chunk::text).toList());
        assertEquals(List.of(1.25, 33.0, 90.0), chunks.stream().map(TranscriptChunker.Chunk::start).toList());
        assertEquals(List.of(32.0, 34.0, 150.0), chunks.stream().map(TranscriptChunker.Chunk::end).toList());
        assertEquals("[00:01] first\n[00:16] second", chunks.getFirst().timedText());
        assertThrows(IOException.class, () -> TranscriptChunker.chunk(json.readTree("""
                {"transcription":[{"text":"no offsets"}]}
                """)));
    }

    @Test
    void rejectsInputOutsideSharedStorageEvenViaSymlink() throws IOException {
        var uploads = Files.createDirectory(root.resolve("uploads"));
        var outside = Files.createFile(root.resolve("outside.mp4"));
        var link = Files.createSymbolicLink(uploads.resolve("link.mp4"), outside);
        var tool = new VideoIngestionMcpTools(store, json, uploads, "ffmpeg", "whisper-cli", outside, 5);
        assertEquals("ERROR: UPLOAD_UNREADABLE", tool.ingestVideo("a", link.toString()));
        verifyNoInteractions(store);
    }
}
