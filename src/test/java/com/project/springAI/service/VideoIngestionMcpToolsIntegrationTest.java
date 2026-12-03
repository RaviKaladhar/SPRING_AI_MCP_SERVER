package com.project.springAI.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisabledOnOs(OS.WINDOWS)
@ExtendWith(MockitoExtension.class)
class VideoIngestionMcpToolsIntegrationTest {
    @TempDir Path root;
    @Captor ArgumentCaptor<List<Document>> docs;
    final VectorStore store = mock(VectorStore.class);

    @Test
    void invokesBothCommandsAndIndexesWhisperJson() throws Exception {
        var service = tools("""
                [ "$1" = "-m" ] && [ -f "$2" ] && [ "$3" = "-f" ] && [ -s "$4" ] || exit 9
                [ "$5" = "-oj" ] && [ "$6" = "-of" ] || exit 10
                echo '{"transcription":[{"offsets":{"from":65125,"to":70875},"text":" hello"},{"offsets":{"from":71500,"to":76000},"text":" deadline is Friday"}]}' > "$7.json"
                """);
        assertEquals("SUCCESS: Ingested video a with 1 chunks", service.ingestVideo("a", "uploaded video.mp4"));
        verify(store).add(docs.capture());
        var doc = docs.getValue().getFirst();
        assertEquals("hello deadline is Friday", doc.getText());
        assertEquals("a", doc.getMetadata().get("videoId"));
        assertEquals(65.125, doc.getMetadata().get("startTime"));
        assertEquals(76.0, doc.getMetadata().get("endTime"));
        when(store.similaritySearch(any(org.springframework.ai.vectorstore.SearchRequest.class))).thenReturn(List.of(doc));
        assertEquals(List.of("[01:05] hello\n[01:11] deadline is Friday"), service.searchVideoTranscript("a", "deadline"));
        assertClean();
    }

    @Test
    void subprocessFailureLeavesNoDocumentsOrWorkingFiles() throws Exception {
        var result = tools("echo 'failure' >&2; exit 23").ingestVideo("a", "uploaded video.mp4");
        assertEquals("ERROR: TRANSCRIPTION_FAILED", result);
        verifyNoInteractions(store);
        assertClean();
    }

    private VideoIngestionMcpTools tools(String whisperScript) throws IOException {
        var model = Files.createFile(root.resolve("model with spaces.bin"));
        Files.createFile(root.resolve("uploaded video.mp4"));
        Path ffmpeg = script("ffmpeg", "for arg do last=\"$arg\"; done; printf pcm > \"$last\"");
        return new VideoIngestionMcpTools(store, JsonMapper.builder().build(), root, ffmpeg.toString(),
                script("whisper cli", whisperScript).toString(), model, 5);
    }

    private Path script(String name, String content) throws IOException {
        Path file = Files.writeString(root.resolve(name), "#!/bin/sh\nset -eu\n" + content + "\n");
        assertTrue(file.toFile().setExecutable(true));
        return file;
    }

    private void assertClean() throws IOException {
        try (var files = Files.list(root)) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().startsWith(".ingest-")));
        }
        assertTrue(Files.isRegularFile(root.resolve("uploaded video.mp4")));
    }
}
