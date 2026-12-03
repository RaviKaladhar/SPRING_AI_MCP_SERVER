#!/bin/bash

echo "🚀 Starting Video Q&A Backend with Qdrant..."

# Start Qdrant vector store
echo "📦 Starting Qdrant vector store..."
docker-compose up -d

# Wait for Qdrant to be ready
echo "⏳ Waiting for Qdrant to be ready..."
for i in {1..30}; do
  if curl -s http://localhost:6333/health > /dev/null; then
    echo "✅ Qdrant is ready!"
    break
  fi
  echo "  Attempt $i/30..."
  sleep 2
done

# Start Spring Boot application
echo "🚀 Starting Spring Boot application..."
./gradlew bootRun

