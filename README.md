"# AI-Editor Project (Spring Boot & Angular)" 
# Real-time Collaborative Code Editor - Spring Boot Backend

## Project Overview

This is a Spring Boot backend for a real-time collaborative code editor with AI-powered code completion using Google's Gemini API. The backend supports:

- **Real-time collaboration** via WebSocket (STOMP protocol)
- **AI code completion** using Gemini API
- **Session management** for multiple editing rooms
- **Cursor tracking** for collaborators

## Architecture

```
┌─────────────┐         WebSocket/STOMP        ┌──────────────────┐
│   Angular   │◄──────────────────────────────►│   Spring Boot    │
│   Frontend  │                                 │     Backend      │
└─────────────┘         REST API                └──────────────────┘
       │                                                 │
       │           POST /api/complete                    │
       └────────────────────────────────────────────────┘
                                                         │
                                                         ▼
                                              ┌─────────────────┐
                                              │   Gemini API    │
                                              │  (Google Cloud) │
                                              └─────────────────┘
```

### Key Components:

1. **WebSocket Server**: Enables real-time bidirectional communication
2. **Room Service**: Manages collaborative sessions and user presence
3. **Gemini Service**: Proxy for secure AI code completion requests
4. **REST Controller**: Handles HTTP endpoints for completions and room data

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- Gemini API Key (from Google AI Studio)

## Setup Instructions

### 1. Clone the Repository

```bash
git clone <repository-url>
cd code-editor-backend
```

### 2. Get Gemini API Key

1. Visit [Google AI Studio](https://makersuite.google.com/app/apikey)
2. Sign in with your Google account
3. Click "Create API Key"
4. Copy the generated API key

### 3. Configure the Application

Create or edit `src/main/resources/application.yml`:

```yaml
server:
  port: 8080

gemini:
  api:
    key: YOUR_GEMINI_API_KEY_HERE
    url: https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent

cors:
  allowed-origins: http://localhost:4200,http://localhost:3000
```

**Alternative**: Set environment variable:
```bash
export GEMINI_API_KEY=your-api-key-here
```

### 4. Build the Project

```bash
mvn clean install
```

### 5. Run the Application

```bash
mvn spring-boot:run
```

Or run the JAR directly:
```bash
java -jar target/code-editor-backend-1.0.0.jar
```

The server will start on `http://localhost:8080`

## API Endpoints

### REST Endpoints

#### 1. Code Completion
```http
POST /api/complete
Content-Type: application/json

{
  "code": "function calculateSum(a, b) {\n  return ",
  "cursorPosition": 45,
  "language": "javascript",
  "currentLine": "return "
}
```

**Response:**
```json
{
  "suggestions": [
    "a + b;",
    "a + b",
    "(a + b);"
  ],
  "error": null
}
```

#### 2. Get Room Session
```http
GET /api/room/{roomId}
```

**Response:**
```json
{
  "roomId": "room123",
  "content": "const x = 10;",
  "connectedUsers": ["user1", "user2"],
  "lastModified": 1699564800000
}
```

#### 3. Get Room Cursors
```http
GET /api/room/{roomId}/cursors
```

### WebSocket Endpoints

Connect to WebSocket: `ws://localhost:8080/ws`

#### Subscribe to Topics:
- `/topic/room/{roomId}/changes` - Code changes
- `/topic/room/{roomId}/cursors` - Cursor updates
- `/topic/room/{roomId}/users` - User join/leave events

#### Send Messages:
- `/app/room/{roomId}/code-change` - Send code changes
- `/app/room/{roomId}/cursor` - Send cursor position
- `/app/room/{roomId}/join` - Join a room

## Prompt Engineering for Gemini

### Strategy

The prompt sent to Gemini is carefully crafted to:

1. **Set context**: Identify as a code completion assistant
2. **Provide code context**: Include the current code state
3. **Specify language**: JavaScript/TypeScript by default
4. **Request format**: Ask for completions without explanations
5. **Limit suggestions**: Request 3-5 most likely completions

### Example Prompt:
```
You are a code completion assistant. Given the following JavaScript code, 
suggest the next 3-5 most likely code completions.

Code:
function calculateSum(a, b) {
  return 

Current line: return 

Provide ONLY the code completions, one per line, without explanations or 
markdown formatting. Each completion should be a single line that could 
follow the current context.
```

### Response Parsing

The backend:
1. Receives Gemini's JSON response
2. Extracts the text from `candidates[0].content.parts[0].text`
3. Splits by newlines
4. Filters out markdown code blocks and comments
5. Returns clean array of suggestions

## Testing

### Test Code Completion

```bash
curl -X POST http://localhost:8080/api/complete \
  -H "Content-Type: application/json" \
  -d '{
    "code": "const greeting = ",
    "cursorPosition": 18,
    "language": "javascript",
    "currentLine": "const greeting = "
  }'
```

### Test WebSocket Connection

Use a WebSocket client or the Angular frontend to:
1. Connect to `ws://localhost:8080/ws`
2. Subscribe to `/topic/room/test123/changes`
3. Send a message to `/app/room/test123/code-change`

### Test Room Management

```bash
# Create/Get a room
curl http://localhost:8080/api/room/myroom123

# Get cursors in room
curl http://localhost:8080/api/room/myroom123/cursors
```

## Frontend Integration Guide

### WebSocket Connection (Angular)

```typescript
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const client = new Client({
  webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
  onConnect: () => {
    // Subscribe to room changes
    client.subscribe('/topic/room/myroom/changes', (message) => {
      const change = JSON.parse(message.body);
      // Update editor content
    });
    
    // Send code changes
    client.publish({
      destination: '/app/room/myroom/code-change',
      body: JSON.stringify({
        roomId: 'myroom',
        userId: 'user123',
        content: editorContent,
        changeType: 'INSERT'
      })
    });
  }
});

client.activate();
```

### Code Completion Request

```typescript
async getCompletions(code: string, cursorPos: number) {
  const response = await fetch('http://localhost:8080/api/complete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      code: code,
      cursorPosition: cursorPos,
      language: 'javascript',
      currentLine: getCurrentLine(code, cursorPos)
    })
  });
  
  const data = await response.json();
  return data.suggestions;
}
```

## Assumptions & Simplifications

1. **No Authentication**: Room IDs act as passwords; anyone with the ID can join
2. **In-Memory Storage**: Room data is lost on server restart
3. **Simple Conflict Resolution**: Last write wins (no operational transformation)
4. **Basic Error Handling**: Errors are logged but may need more robust handling
5. **Single Gemini Model**: Uses only gemini-pro model

## Next Steps / Improvements

If more time were available:

1. **Persistent Storage**: Add database (PostgreSQL/MongoDB) for room persistence
2. **User Authentication**: Implement JWT-based auth with user management
3. **Operational Transform**: Use Yjs or similar for proper CRDT synchronization
4. **Rate Limiting**: Implement API rate limiting for Gemini calls
5. **Caching**: Cache frequent completion requests
6. **Room Expiry**: Auto-delete inactive rooms after timeout
7. **Multiple Languages**: Support syntax-aware completions for various languages
8. **Streaming**: Support streaming completions for faster UX
9. **Metrics & Monitoring**: Add Prometheus/Grafana for observability
10. **Docker**: Containerize the application

## Troubleshooting

### CORS Issues
- Ensure frontend URL is in `cors.allowed-origins` in application.yml
- Check browser console for specific CORS errors

### WebSocket Connection Failed
- Verify server is running on correct port
- Check firewall settings
- Try using SockJS fallback

### Gemini API Errors
- Verify API key is correct and active
- Check API quota limits in Google Cloud Console
- Ensure proper internet connectivity

## License

MIT License - Feel free to use for learning purposes.

## Contact

For questions or issues, please open a GitHub issue or contact the development team.