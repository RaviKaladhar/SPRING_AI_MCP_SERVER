import React, { useState, useRef, useEffect } from 'react';
import axios from 'axios';
import './App.css';

const API_BASE = 'http://localhost:8080/api/v2/videos';

interface VideoStatus {
  videoId: string;
  fileName: string;
  status: string;
  totalSegments?: number;
  uploadedAt: string;
  processedAt?: string;
  errorMessage?: string;
}

interface ChatResponse {
  answer: string;
  citations: Citation[];
  chunksUsed: number;
}

interface Citation {
  timestamp: string;
  startSeconds: number;
  endSeconds: number;
  text: string;
}

function App() {
  const [videoId, setVideoId] = useState<string | null>(null);
  const [videoStatus, setVideoStatus] = useState<VideoStatus | null>(null);
  const [videoFile, setVideoFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);
  const [processing, setProcessing] = useState(false);
  const [question, setQuestion] = useState('');
  const [chatResponse, setChatResponse] = useState<ChatResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const videoRef = useRef<HTMLVideoElement>(null);

  // Poll video status
  useEffect(() => {
    if (!videoId || videoStatus?.status === 'READY' || videoStatus?.status === 'FAILED') {
      return;
    }

    const interval = setInterval(() => {
      checkStatus();
    }, 2000);

    return () => clearInterval(interval);
  }, [videoId, videoStatus]);

  const checkStatus = async () => {
    if (!videoId) return;
    try {
      const response = await axios.get<VideoStatus>(`${API_BASE}/${videoId}/status`);
      setVideoStatus(response.data);
      if (response.data.status === 'READY') {
        setProcessing(false);
      }
    } catch (error) {
      console.error('Error checking status:', error);
    }
  };

  const handleUpload = async () => {
    if (!videoFile) return;

    setUploading(true);
    const formData = new FormData();
    formData.append('file', videoFile);
    formData.append('collectionName', 'default');

    try {
      const response = await axios.post(`${API_BASE}/upload`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      
      const newVideoId = response.data.videoId;
      setVideoId(newVideoId);
      setVideoStatus({ ...response.data, uploadedAt: new Date().toISOString() });
      setProcessing(true);
    } catch (error) {
      console.error('Upload failed:', error);
      alert('Upload failed. Check console for details.');
    } finally {
      setUploading(false);
    }
  };

  const handleAskQuestion = async () => {
    if (!question || !videoId) return;

    setLoading(true);
    try {
      const response = await axios.post<ChatResponse>(
        `${API_BASE}/${videoId}/chat`,
        { question, maxContextChunks: 5 }
      );
      setChatResponse(response.data);
    } catch (error) {
      console.error('Chat failed:', error);
      alert('Failed to get answer. Check console for details.');
    } finally {
      setLoading(false);
    }
  };

  const handleTimestampClick = (seconds: number) => {
    if (videoRef.current) {
      videoRef.current.currentTime = seconds;
      videoRef.current.play();
    }
  };

  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  return (
    <div className="app">
      <header className="app-header">
        <h1>🎥 Video Q&A</h1>
        <p>Ask questions about your videos. Get answers with exact timestamps.</p>
      </header>

      <div className="container">
        {/* Upload Section */}
        <div className="upload-section card">
          <h2>1. Upload Video</h2>
          <div className="upload-box">
            <input
              type="file"
              accept="video/*"
              onChange={(e) => setVideoFile(e.target.files?.[0] || null)}
              disabled={uploading}
            />
            <button onClick={handleUpload} disabled={!videoFile || uploading}>
              {uploading ? 'Uploading...' : 'Upload & Process'}
            </button>
          </div>
        </div>

        {/* Status Section */}
        {videoStatus && (
          <div className="status-section card">
            <h2>2. Processing Status</h2>
            <div className="status-info">
              <p><strong>Video ID:</strong> {videoStatus.videoId}</p>
              <p><strong>Status:</strong> <span className={`status ${videoStatus.status.toLowerCase()}`}>{videoStatus.status}</span></p>
              {videoStatus.totalSegments && (
                <p><strong>Segments:</strong> {videoStatus.totalSegments}</p>
              )}
              {videoStatus.errorMessage && (
                <p className="error"><strong>Error:</strong> {videoStatus.errorMessage}</p>
              )}
            </div>
          </div>
        )}

        {/* Video Player Section */}
        {videoId && videoStatus?.status === 'READY' && (
          <div className="video-section card">
            <h2>3. Video Player</h2>
            <video
              ref={videoRef}
              width="100%"
              controls
              style={{ marginBottom: '20px', borderRadius: '8px' }}
            >
              <source src={`${API_BASE}/${videoId}/stream`} type="video/mp4" />
              Your browser does not support the video tag.
            </video>
          </div>
        )}

        {/* Chat Section */}
        {videoStatus?.status === 'READY' && (
          <div className="chat-section card">
            <h2>4. Ask Questions</h2>
            <div className="question-input">
              <input
                type="text"
                placeholder="Ask a question about the video..."
                value={question}
                onChange={(e) => setQuestion(e.target.value)}
                disabled={loading}
                onKeyPress={(e) => e.key === 'Enter' && handleAskQuestion()}
              />
              <button onClick={handleAskQuestion} disabled={!question || loading}>
                {loading ? 'Thinking...' : 'Ask'}
              </button>
            </div>

            {chatResponse && (
              <div className="answer-section">
                <div className="answer">
                  <h3>Answer</h3>
                  <p>{chatResponse.answer}</p>
                </div>

                {chatResponse.citations.length > 0 && (
                  <div className="citations">
                    <h3>Citations ({chatResponse.citations.length})</h3>
                    <div className="citation-list">
                      {chatResponse.citations.map((citation, idx) => (
                        <div key={idx} className="citation">
                          <button
                            className="timestamp-btn"
                            onClick={() => handleTimestampClick(citation.startSeconds)}
                          >
                            [{citation.timestamp}]
                          </button>
                          <p className="citation-text">{citation.text}</p>
                        </div>
                      ))}
                    </div>
                  </div>
                )}

                <p className="chunks-used">Context from {chatResponse.chunksUsed} transcript segments</p>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}

export default App;
