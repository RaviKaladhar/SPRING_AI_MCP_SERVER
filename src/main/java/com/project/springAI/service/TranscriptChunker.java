package com.project.springAI.service;

import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

final class TranscriptChunker {
    record Segment(double start, double end, String text) {}

    record Chunk(List<Segment> segments) {
        Chunk {
            segments = List.copyOf(segments);
        }

        double start() { return segments.getFirst().start(); }
        double end() { return segments.stream().mapToDouble(Segment::end).max().orElseThrow(); }
        String text() { return segments.stream().map(Segment::text).collect(Collectors.joining(" ")); }
        String timedText() {
            return segments.stream().map(s -> timestamp(s.start()) + " " + s.text())
                    .collect(Collectors.joining("\n"));
        }
    }

    static String timestamp(double seconds) {
        long whole = (long) seconds;
        return String.format(Locale.ROOT, "[%02d:%02d]", whole / 60, whole % 60);
    }

    static List<Chunk> chunk(JsonNode root) throws IOException {
        var segments = root.path("transcription");
        if (!segments.isArray()) throw new IOException("Missing whisper.cpp transcription array");
        List<Chunk> chunks = new ArrayList<>();
        List<Segment> group = new ArrayList<>();
        double end = 0, previousStart = -1;
        for (var segment : segments) {
            String words = segment.path("text").asString("").strip();
            if (words.isEmpty()) continue;
            // whisper-cli -oj emits absolute offsets in milliseconds.
            var offsets = segment.path("offsets");
            double from = seconds(offsets.path("from")), to = seconds(offsets.path("to"));
            if (to < from || from < previousStart) throw new IOException("Out-of-order whisper.cpp offsets");
            previousStart = from;
            // Do not invent word timings to split an indivisible long segment.
            if (!group.isEmpty()) {
                double start = group.getFirst().start();
                if (end - start >= 30 || to - start > 45) {
                    chunks.add(new Chunk(group));
                    group.clear();
                }
            }
            end = group.isEmpty() ? to : Math.max(end, to);
            group.add(new Segment(from, to, words));
        }
        if (!group.isEmpty()) chunks.add(new Chunk(group));
        return chunks;
    }

    private static double seconds(JsonNode milliseconds) throws IOException {
        if (!milliseconds.isNumber()) throw new IOException("Missing numeric whisper.cpp offset");
        double value = milliseconds.doubleValue() / 1000;
        if (!Double.isFinite(value) || value < 0) throw new IOException("Invalid whisper.cpp offset");
        return value;
    }
}
