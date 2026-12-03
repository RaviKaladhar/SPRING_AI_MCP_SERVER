# Video Q&A with Spring AI

Upload a video, ask about its spoken content, and click a timestamp in the
answer to seek to that moment. This repository hosts the MCP tools for
transcribing videos and searching their transcripts.

The browser calls the **client** REST API on port 8081. The client calls the
**server** tools over MCP SSE on port 8080. Both Java processes must see the
same absolute upload directory (default: `${user.home}/video-rag-storage`).
Keep the three repositories side by side:

| Repository | Role |
|---|---|
| `SPRING_AI_MCP_SERVER` (this repo) | Transcribes speech and searches Qdrant for timestamped passages. |
| [SPRING_AI_MCP_CLIENT](https://github.com/RaviKaladhar/SPRING_AI_MCP_CLIENT) | Accepts uploads, streams video, and gives Gemma access to transcript search. |
| [SPRING_AI_MCP_FRONTEND](https://github.com/RaviKaladhar/SPRING_AI_MCP_FRONTEND) | Displays answers and seeks to the cited moment in the player. |

## Prerequisites

- Java 21, Maven 3.9+ (or the included Gradle wrappers), and Node.js 18+ with npm.
- FFmpeg and a built [whisper.cpp](https://github.com/ggml-org/whisper.cpp)
  `whisper-cli` executable on the **server** machine.
- A whisper.cpp **GGML `.bin`** model. For example, from a whisper.cpp checkout
  run `bash models/download-ggml-model.sh base.en`. Set the absolute path to
  the resulting `models/ggml-base.en.bin` in the server configuration. An Ollama
  model or a Hugging Face model directory cannot substitute for this file.
- Qdrant on gRPC port `6334`; Ollama on port `11434`.

From `SPRING_AI_MCP_SERVER`:

```sh
# If you already run Ollama locally, start only Qdrant:
docker compose up -d qdrant
ollama pull embeddinggemma
ollama pull gemma4

# Alternatively use the bundled Ollama service instead of a host Ollama:
# docker compose up -d qdrant ollama
# docker compose exec ollama ollama pull embeddinggemma
# docker compose exec ollama ollama pull gemma4
```

Qdrant's REST port is `6333`; do not use that port in Spring's Qdrant
configuration. Schema initialization creates a missing collection; it does not
migrate a collection previously created for another embedding model. Select a
fresh collection name if an existing collection uses a different dimension.

## Start the application

In the **server** `src/main/resources/application.yml`, configure these paths
directly or export the corresponding environment variables in the server shell:

| Property | Environment variable | Default |
|---|---|---|
| `video.ffmpeg.executable` | `FFMPEG_EXECUTABLE` | `ffmpeg` on `PATH` |
| `video.whisper.executable` | `WHISPER_EXECUTABLE` | `whisper-cli` on `PATH` |
| `video.whisper.model` | `WHISPER_MODEL` | `${user.home}/models/ggml-base.en.bin` |
| `video.storage.path` (both apps) | `VIDEO_STORAGE_PATH` | `${user.home}/video-rag-storage` |
| `video.process-timeout-seconds` | `VIDEO_PROCESS_TIMEOUT_SECONDS` | `1800` per external command |

Use the same OS user for both Java processes, or set `VIDEO_STORAGE_PATH`
to the same absolute directory for both.

Run each command group in its own terminal from the parent of the three
checkouts, starting the server first. If Maven is not installed, use
`./gradlew bootRun` in each Java repository instead.

```sh
cd SPRING_AI_MCP_SERVER
mvn clean compile
mvn spring-boot:run
```

```sh
cd SPRING_AI_MCP_CLIENT
mvn clean compile
mvn spring-boot:run
```

```sh
cd SPRING_AI_MCP_FRONTEND
npm ci
npm run dev
```

Open <http://localhost:5173>. Upload a video with speech, wait for **READY**,
ask a question, and click a bracketed timestamp to seek. Use a container and
codec supported by your browser (e.g. H.264/AAC MP4); transcription does not
transcode the video for playback. For chat, Gemma receives the question and a
search tool scoped to the selected video. Gemma supplies the query; the MCP
server runs the semantic search and returns timestamped passages.
Search uses longer chunks for context, but each returned line has the start
time of its original Whisper segment. These are approximate speech boundaries,
not word-level timings. Re-upload previously indexed videos to get line-level
citations; older chunks only have their passage start.
The Vite development server proxies `/api`
to `127.0.0.1:8081`. If serving `dist/` separately, route `/api` to the client.

## Exercise the same endpoints from a terminal

```sh
api=http://localhost:8081/api/videos
id=$(curl -fsS -F 'file=@clip.mp4' "$api/upload" | jq -er .videoId)
curl -fsS "$api/$id/status"                 # repeat until READY or FAILED
curl -sS -D - -o /dev/null -r 0-127 "$api/$id/stream"   # 206, Content-Range
curl -fsS -H 'Content-Type: application/json' \
  -d '{"question":"What does the speaker say?"}' "$api/$id/chat"
```

Status is held in the client's memory. After restarting it, upload again to
obtain a current video ID. If ingestion fails, inspect the status response
and server logs; missing executables, unreadable models, silent videos, or
unavailable dependencies do not produce a mock transcript.
