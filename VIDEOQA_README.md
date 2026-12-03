# Video Q&A Web Application - RAG with Qdrant & Ollama

A production-ready **Retrieval-Augmented Generation (RAG)** system that enables semantic Q&A over video transcripts. Upload any video, get automatic transcription with timestamps, vectorize into Qdrant, and ask intelligent questions with grounded answers citing exact video moments.

**Tech Stack**: Java 21 · Spring Boot 4.1 · Spring AI 2.0 · Ollama (local) · Qdrant (vector DB) · React/Vite

## 🚀 Quick Start

### Prerequisites
- Java 21+
- Docker & Docker Compose
- Ollama running locally with:
  - `embeddinggemma` model (768-dim embeddings)
  - `gemma4` model (chat)
- FFmpeg (for audio extraction)
- whisper.cpp (optional, for transcription)

### Setup

1. **Clone & Install**
```bash
cd SPRING_AI_MCP_SERVER
chmod +x start.sh
```

2. **Start Qdrant Vector Store**
```bash
docker-compose up -d
# Verify: curl http://localhost:6333/health
```

3. **Configure Ollama (if not already running)**
```bash
# Terminal 1
ollama serve

# Terminal 2
ollama pull embeddinggemma
ollama pull gemma4
```

4. **Run Application**
```bash
./start.sh
# Or manually:
./gradlew bootRun
```

App runs on `http://localhost:8080`

## 📁 Architecture

### Backend Structure
```
src/main/java/com/project/springAI/
├── entity/
│   └── VideoFile.java               # Video metadata & status tracking
├── repository/
│   └── VideoFileRepository.java      # JPA persistence
├── service/
│   ├── VideoIngestionService.java    # FFmpeg + Whisper + Qdrant vectorization
│   └── VideoChatService.java         # RAG-based semantic search & answering
├── controller/
│   └── VideoController.java          # REST endpoints
├── dto/
│   ├── VideoUploadResponse.java
│   ├── VideoStatusResponse.java
│   ├── VideoChatRequest.java
│   └── VideoChatResponse.java
└── config/
    ├── ApplicationConfig.java        # ChatClient bean
    └── VectorStoreConfig.java        # Qdrant auto-config

src/main/resources/
└── application.yml                   # Spring AI + Qdrant config
```

### Key Components

#### VideoIngestionService
- **Input**: Video file + collection name
- **Process**:
  1. Extract audio (FFmpeg) → 16kHz mono WAV
  2. Transcribe (whisper.cpp) → JSON with timestamps
  3. Parse → Split into ~30-45 second chunks
  4. Vectorize → Embed each chunk with `embeddinggemma`
  5. Store → Persist in Qdrant with metadata (videoId, timestamps)
- **Output**: VideoFile record + vectors in Qdrant

#### VideoChatService
- **Input**: Video ID + question
- **Process**:
  1. Query Qdrant → Retrieve top 5 semantically similar chunks
  2. Build context → Format chunks with timestamps
  3. Generate answer → Send to `gemma4` with context
  4. Extract citations → Parse [MM:SS] timestamps from answer
  5. Link to source → Map timestamps back to original chunks
- **Output**: Answer + timestamp citations

#### VideoController (REST)
```
POST   /api/v2/videos/upload           # Upload video (async processing)
GET    /api/v2/videos/{videoId}/status # Check processing status
POST   /api/v2/videos/{videoId}/chat   # Ask question about video
GET    /api/v2/videos/{videoId}/stream # Stream video file
```

## 🔄 Workflow

```
1. Upload Video
   POST /api/v2/videos/upload
   → Returns videoId + PROCESSING status

2. Poll Status
   GET /api/v2/videos/{videoId}/status
   → Monitors: UPLOADING → PROCESSING → TRANSCRIBING → VECTORIZING → READY

3. Ask Question
   POST /api/v2/videos/{videoId}/chat
   {
     "question": "What is discussed at 05:30?",
     "maxContextChunks": 5
   }
   → Returns answer with [MM:SS] citations

4. Frontend Links Timestamps
   Click [05:30] in answer → Video player seeks & plays
```

## 🧪 Testing

```bash
# Build & test
./gradlew test

# Integration test example (after app is running):
curl -X POST http://localhost:8080/api/v2/videos/upload \
  -F "file=@sample.mp4" \
  -F "collectionName=demo"

# Poll status
curl http://localhost:8080/api/v2/videos/{videoId}/status

# Ask question
curl -X POST http://localhost:8080/api/v2/videos/{videoId}/chat \
  -H "Content-Type: application/json" \
  -d '{"question": "What is the main topic?"}'
```

## 📊 Configuration

**application.yml** key settings:
```yaml
spring.ai:
  ollama:
    base-url: http://localhost:11434
    embedding:
      options:
        model: embeddinggemma        # 768-dim vectors
    chat:
      options:
        model: gemma4               # 8B chat model
        num-ctx: 8192               # Context window

  vectorstore:
    qdrant:
      host: localhost
      port: 6334
      collection-name: video-rag
      embedding-dimension: 768      # Must match embeddinggemma
```

## 🎯 Why This Architecture?

| Component | Why |
|-----------|-----|
| **Qdrant** | Vector DB purpose-built for RAG; local deployment; filters by videoId |
| **Ollama local** | No API costs; privacy; deterministic (useful for testing) |
| **FFmpeg** | Industry standard for video/audio processing |
| **Async processing** | Video upload returns immediately; heavy lifting in background |
| **Timestamp metadata** | Every chunk knows its time range → Citations link back to video |
| **Spring AI** | Abstracts Ollama/Qdrant APIs; easy to swap providers later |

## 🚀 Production Deployment

### Scale Options

**Local Development** (Current)
- Qdrant: Docker container on localhost
- Ollama: Local GPU/CPU
- Storage: Local filesystem

**Single Server**
- Qdrant: Docker Compose with volume persistence
- Ollama: Native installation (GPU accelerated)
- Storage: NFS or S3-compatible
- Video processing: Message queue (RabbitMQ/Kafka) if scaling

**Distributed**
- Qdrant: Cloud (Qdrant Cloud) or self-hosted cluster
- Ollama: Scaled horizontally with load balancer
- API Gateway: Kong/AWS API Gateway
- Storage: S3/Cloud Storage
- Async: Message broker + worker pool

### Upgrade Path
1. Replace in-memory ChatClient with streaming
2. Add Redis caching for frequent queries
3. Implement request queuing for high-volume
4. Use Qdrant Cloud for HA/scaling
5. Switch to commercial embeddings (OpenAI) for speed

## 🔐 Security Checklist

- [ ] Validate video file types (whitelist .mp4, .mov, .mkv)
- [ ] Scan uploads for malware
- [ ] Rate limit video processing (1 per user/hour)
- [ ] Rate limit chat queries (10/minute)
- [ ] Sanitize transcript text before displaying
- [ ] Auth: Add JWT tokens for API endpoints
- [ ] Isolate video storage per organization
- [ ] Enable Qdrant API key authentication

## 📈 Monitoring

Add observability (via Spring Boot Actuator):
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus
  metrics:
    tags:
      application: video-rag
```

Track:
- Video processing time (avg/p95)
- Qdrant query latency
- Ollama inference time
- Error rates per endpoint

## 🎓 Key Concepts

### Retrieval-Augmented Generation (RAG)
1. **Retrieval** → Find relevant docs via semantic search
2. **Augmentation** → Add docs as context to prompt
3. **Generation** → LLM answers grounded in context

**Benefit**: Answers cite sources; reduces hallucinations

### Vector Embeddings
- `embeddinggemma`: Converts text → 768-dim vector
- Semantic similarity measured by cosine distance
- Stored in Qdrant for fast nearest-neighbor search

### Chunking Strategy
- Split by time (not random length)
- Keep ~30-45 second chunks (transcription accuracy boundary)
- Preserve metadata (startTime, endTime, videoId)
- Enables exact timestamp citations

## 🐛 Troubleshooting

**Ollama not responding**
```bash
curl http://localhost:11434/api/tags
# If empty, run: ollama pull embeddinggemma && ollama pull gemma4
```

**Qdrant connection refused**
```bash
docker-compose logs qdrant
# Ensure port 6334 is exposed and service is healthy
```

**Video processing stuck**
```bash
# Check logs
./gradlew bootRun | grep VideoIngestionService
# FFmpeg might be missing or whisper.cpp path wrong
```

**Embedding dimension mismatch**
- Error: "768 != 2048 dimensions"
- Fix: `embeddinggemma` model must match config (768-dim)
- Verify: `curl http://localhost:11434/api/show -d '{"name":"embeddinggemma"}'`

## 📚 Resources

- [Spring AI Docs](https://docs.spring.io/spring-ai/reference/)
- [Qdrant Vector Search](https://qdrant.tech/documentation/)
- [Ollama Models](https://ollama.ai)
- [RAG Patterns](https://www.anthropic.com/research/improving-rag-with-citations)

## 📄 License

This project is part of a portfolio demonstration. Use freely for learning.

---

**Next Steps**:
1. ✅ Backend + API ready
2. ⏳ Build React frontend (video player + chat UI)
3. ⏳ Add authentication (JWT)
4. ⏳ Deploy to production
