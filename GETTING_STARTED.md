# Getting Started - Video Q&A with RAG

This guide walks you through setting up and running the complete Video Q&A system end-to-end.

## 🎯 What You'll Build

A web application that:
1. Accepts video uploads (MP4, MOV, MKV)
2. Automatically transcribes audio with timestamps
3. Embeds transcripts into a vector database
4. Answers natural language questions grounded in video content
5. Shows exact timestamps `[MM:SS]` for every answer
6. Clicking timestamps seeks the video to that moment

**Tech**: Java 21 · Spring Boot · Spring AI · Ollama (local LLM + embeddings) · Qdrant (vector DB) · React/Vite

---

## 📋 Prerequisites

Before starting, install:

### 1. Java 21
```bash
# macOS (Homebrew)
brew install openjdk@21

# Linux (Ubuntu/Debian)
sudo apt-get install openjdk-21-jdk

# Verify
java -version  # Should show 21.x
```

### 2. Docker & Docker Compose
```bash
# macOS
brew install docker docker-compose

# Or use Docker Desktop: https://www.docker.com/products/docker-desktop

# Verify
docker --version
docker-compose --version
```

### 3. Ollama (Local LLM)
```bash
# Download from https://ollama.ai
# Or macOS:
brew install ollama

# Start Ollama service
ollama serve

# In another terminal, pull required models:
ollama pull embeddinggemma
ollama pull gemma4

# Verify models are ready
curl http://localhost:11434/api/tags | jq .models[].name
# Should show: embeddinggemma, gemma4, etc.
```

### 4. FFmpeg (Optional - for transcription)
```bash
# macOS
brew install ffmpeg

# Linux (Ubuntu/Debian)
sudo apt-get install ffmpeg

# Verify
ffmpeg -version
```

### 5. whisper.cpp (Optional - for transcription)
```bash
# If you want to use whisper.cpp instead of a mock
# Install from: https://github.com/ggerganov/whisper.cpp
# Or ignore - the app has fallback transcription
```

### 6. Node.js 18+ (For Frontend)
```bash
# macOS
brew install node@20

# Or use nvm:
curl -o- https://raw.githubusercontent.com/nvm-sh/nvm/v0.39.0/install.sh | bash
nvm install 20
nvm use 20

# Verify
node --version  # Should be 18.x or higher
npm --version   # Should be 9.x or higher
```

---

## 🚀 Setup Steps

### Step 1: Clone & Navigate
```bash
cd /Users/rkamired/IdeaProjects/SPRING_AI_MCP_SERVER
```

### Step 2: Start Qdrant Vector Store
```bash
# This starts a Docker container with Qdrant
docker-compose up -d

# Verify it's running
curl http://localhost:6333/health

# You should see:
# {
#   "title": "Qdrant",
#   "version": "...",
#   "status": "ok"
# }

# Check logs if issues
docker-compose logs qdrant
```

### Step 3: Verify Ollama Is Running
```bash
# In a separate terminal, ensure Ollama is running
ollama serve

# In another terminal, test models
curl http://localhost:11434/api/tags
```

### Step 4: Build & Start Backend
```bash
# Make start script executable
chmod +x start.sh

# Option A: Use startup script (auto-waits for Qdrant)
./start.sh

# Option B: Manual startup
./gradlew bootRun
```

Watch for:
```
o.s.b.w.embedded.tomcat.TomcatWebServer  : Tomcat started on port(s): 8080 (http)
o.s.boot.SpringApplication              : Started SpringAiMcpServerApplication
```

### Step 5: Setup & Start Frontend (New Terminal)
```bash
cd frontend

# Install dependencies
npm install

# Start development server (auto-opens http://localhost:5173)
npm run dev

# Output should show:
#   VITE v5.0.8  ready in 123 ms
#   ➜  Local:   http://localhost:5173/
```

---

## 🎬 Running Your First Video Q&A

### From the Web UI

1. **Open Browser**: http://localhost:5173

2. **Upload Video**:
   - Click file input
   - Select a video (`.mp4`, `.mov`, `.mkv`, or `.webm`)
   - Click "Upload & Process"

3. **Monitor Processing** (auto-updates):
   - **UPLOADING** → File transfer
   - **PROCESSING** → Preparing video
   - **TRANSCRIBING** → Extracting audio & converting to text
   - **VECTORIZING** → Embedding text into Qdrant
   - **READY** → Done! Ready to query

   Processing time: ~1-2 minutes for a 5-minute video (depending on hardware)

4. **Watch Video**: 
   - Once READY, video player appears
   - Click play or use controls

5. **Ask Questions**:
   - Examples:
     - "What is the main topic?"
     - "Who speaks at the beginning?"
     - "What happens around 2 minutes?"
   - Press Enter or click "Ask"
   - Wait for answer (1-2 seconds)

6. **Click Timestamps**:
   - Answer includes `[MM:SS]` citations
   - Click any citation → video seeks to that time & plays
   - Perfect for fact-checking!

### From the Command Line (Testing)

```bash
# 1. Upload video
VIDEO_ID=$(curl -X POST http://localhost:8080/api/v2/videos/upload \
  -F "file=@/path/to/video.mp4" \
  -F "collectionName=demo" \
  | jq -r '.videoId')

echo "Video ID: $VIDEO_ID"

# 2. Poll status (until READY)
watch -n 2 "curl -s http://localhost:8080/api/v2/videos/$VIDEO_ID/status | jq '.status'"

# 3. Ask a question
curl -X POST http://localhost:8080/api/v2/videos/$VIDEO_ID/chat \
  -H "Content-Type: application/json" \
  -d '{"question": "What is the main topic?"}' | jq .

# 4. Get answer with timestamps
# Expect: answer, citations with [MM:SS], chunksUsed count
```

---

## 🔧 Configuration

### Backend Config (`src/main/resources/application.yml`)

```yaml
server:
  port: 8080

video:
  upload:
    dir: ./uploads           # Where videos are stored

spring:
  ai:
    ollama:
      base-url: http://localhost:11434
      embedding:
        options:
          model: embeddinggemma   # 768-dim embeddings
      chat:
        options:
          model: gemma4           # 8B chat model
          num-ctx: 8192           # Context window
    vectorstore:
      qdrant:
        host: localhost
        port: 6334
        collection-name: video-rag
```

### Frontend Config (`frontend/vite.config.ts`)

```typescript
server: {
  port: 5173,
  proxy: {
    '/api': {
      target: 'http://localhost:8080',  // Backend URL
      changeOrigin: true,
    },
  },
}
```

---

## 📊 Architecture Overview

```
User Browser (React)
    ↓ HTTP/REST
Spring Boot API (Java 21)
    ├→ VideoController
    │  ├→ POST /videos/upload
    │  ├→ GET /videos/{id}/status
    │  ├→ POST /videos/{id}/chat
    │  └→ GET /videos/{id}/stream
    │
    ├→ VideoIngestionService (async)
    │  ├→ FFmpeg (extract audio)
    │  ├→ Whisper (transcribe)
    │  └→ Qdrant (vectorize)
    │
    └→ VideoChatService
       ├→ Qdrant (search)
       ├→ Ollama (embed)
       └→ Ollama (chat) → gemma4
           ↓
       Qdrant Vector Store (H2 fallback for dev)
           ↓
       Ollama (local, no internet needed)
```

---

## 🧪 Testing

### Health Checks

```bash
# Backend running?
curl http://localhost:8080/actuator/health

# Qdrant running?
curl http://localhost:6333/health

# Ollama running?
curl http://localhost:11434/api/tags
```

### Sample Test Script

```bash
#!/bin/bash

# Create a simple test video (requires ffmpeg)
ffmpeg -f lavfi -i testsrc=duration=5:size=320x240:rate=1 \
       -f lavfi -i sine=frequency=1000:duration=5 \
       -pix_fmt yuv420p test-video.mp4

# Upload it
curl -X POST http://localhost:8080/api/v2/videos/upload \
  -F "file=@test-video.mp4" \
  -F "collectionName=test"
```

---

## 🐛 Troubleshooting

### "Cannot connect to Ollama at localhost:11434"
```bash
# Check if Ollama is running
curl http://localhost:11434/api/tags

# If not, start it
ollama serve

# If models are missing
ollama pull embeddinggemma
ollama pull gemma4
```

### "Qdrant health check failed"
```bash
# Check container status
docker-compose ps

# View logs
docker-compose logs qdrant

# Restart
docker-compose down && docker-compose up -d
```

### "FFmpeg not found"
```bash
# Either install it:
brew install ffmpeg

# Or disable it (app uses fallback transcription):
# Comment out FFmpeg calls in VideoIngestionService
```

### "Video processing stuck in TRANSCRIBING"
```bash
# Check backend logs for errors
./gradlew bootRun | grep -i transcrib

# Common causes:
# 1. FFmpeg not installed
# 2. Ollama embedding model missing
# 3. Qdrant not responding

# Check each:
ffmpeg -version
curl http://localhost:11434/api/tags | grep embedding
curl http://localhost:6334/health
```

### "Chat returns empty answers"
```bash
# Check Qdrant has stored vectors:
curl http://localhost:6334/collections/video-rag

# Check Ollama chat model:
ollama pull gemma4

# Verify LLM can respond:
curl http://localhost:11434/api/generate -d '{
  "model": "gemma4",
  "prompt": "Hello",
  "stream": false
}' | jq .response
```

---

## 🚀 Next Steps

### Production Deployment

1. **Cloud Qdrant**: Replace localhost with Qdrant Cloud
2. **API Key Auth**: Add JWT to `VideoController`
3. **Rate Limiting**: Spring Security `RateLimiter`
4. **Monitoring**: Prometheus + Grafana
5. **Logging**: ELK Stack for centralized logs
6. **CDN**: CloudFront for video streaming

### Feature Enhancements

- [ ] Real-time transcription (stream while processing)
- [ ] Multi-language support (auto-detect language)
- [ ] Subtitle generation (export as SRT/VTT)
- [ ] Batch video processing
- [ ] User authentication & video library
- [ ] Search across all videos
- [ ] Export QA sessions as documents
- [ ] Fine-tune local LLM on custom content

### Performance Optimization

- [ ] Video chunking (process large videos in parallel)
- [ ] Redis caching for frequent queries
- [ ] GPU acceleration for embeddings
- [ ] Video compression (reduce file size)
- [ ] Lazy loading for video player

---

## 📚 Documentation

- **Backend**: See `VIDEOQA_README.md`
- **API Docs**: Swagger at `/swagger-ui.html` (add dependency to enable)
- **Spring AI**: https://docs.spring.io/spring-ai/reference/
- **Qdrant**: https://qdrant.tech/documentation/
- **Ollama**: https://ollama.ai/library

---

## 🎓 Learning Path

1. **Day 1**: Get it running (follow this guide)
2. **Day 2**: Upload a video, ask questions, understand the flow
3. **Day 3**: Read the code (`VideoIngestionService`, `VideoChatService`)
4. **Day 4**: Modify prompts, adjust chunking strategy
5. **Day 5**: Deploy to production / add features

---

## ✅ Checklist

Before sharing your project:

- [ ] Backend builds without errors (`./gradlew build`)
- [ ] Qdrant running (`docker-compose up -d`)
- [ ] Ollama serving with both models
- [ ] Video upload works
- [ ] Status polling shows all stages
- [ ] Chat returns grounded answers with timestamps
- [ ] Frontend UI is responsive
- [ ] Timestamp clicks seek video correctly
- [ ] All tests pass (`./gradlew test`)
- [ ] README updated with your use case

---

## 💬 Support

Having issues? Check:

1. **Logs**: `./gradlew bootRun | tail -50` (backend) or browser console (frontend)
2. **Health endpoints**: Each service has `/health` endpoint
3. **Docker**: `docker-compose logs -f`
4. **Model availability**: `ollama list`

---

**Ready?** Open http://localhost:5173 and upload your first video! 🎉
