# SupportAI API Documentation

## Overview
SupportAI provides a RESTful API for managing support tickets and retrieving contextual information using AI.

## Base URL
```
https://api.supportai.local/v1
```

## Authentication
All endpoints require Bearer token authentication.
```
Authorization: Bearer YOUR_API_TOKEN
```

## Ticket Management Endpoints

### Create Ticket
**POST** `/tickets`

Creates a new support ticket.

**Request Body:**
```json
{
  "title": "Login not working",
  "description": "Users unable to login with SSO",
  "priority": "HIGH",
  "assignedTo": "support-team-1"
}
```

**Response (201 Created):**
```json
{
  "id": 1001,
  "title": "Login not working",
  "description": "Users unable to login with SSO",
  "status": "OPEN",
  "priority": "HIGH",
  "assignedTo": "support-team-1",
  "createdAt": "2024-12-03T10:30:00",
  "updatedAt": "2024-12-03T10:30:00"
}
```

**Error Responses:**
- `400 Bad Request`: Invalid title or missing required fields
- `401 Unauthorized`: Invalid or missing authentication token
- `500 Internal Server Error`: Server error while creating ticket

---

### Get Ticket Summary
**GET** `/tickets/{id}`

Retrieves details of a specific ticket.

**Path Parameters:**
- `id` (integer, required): The ticket ID

**Response (200 OK):**
```json
{
  "id": 1001,
  "title": "Login not working",
  "description": "Users unable to login with SSO",
  "status": "IN_PROGRESS",
  "priority": "HIGH",
  "assignedTo": "support-team-1",
  "createdAt": "2024-12-03T10:30:00",
  "updatedAt": "2024-12-03T14:00:00"
}
```

**Error Responses:**
- `404 Not Found`: Ticket with given ID doesn't exist
- `401 Unauthorized`: Invalid authentication
- `500 Internal Server Error`: Server error

---

### Update Ticket Status
**PATCH** `/tickets/{id}/status`

Updates the status of a ticket.

**Path Parameters:**
- `id` (integer, required): The ticket ID

**Request Body:**
```json
{
  "status": "RESOLVED"
}
```

**Allowed Status Values:**
- `OPEN` - Ticket just created, not started
- `IN_PROGRESS` - Support team is working on it
- `RESOLVED` - Issue fixed, awaiting confirmation
- `CLOSED` - Ticket completed and archived
- `REOPENED` - Previously resolved ticket reopened

**Response (200 OK):**
```json
{
  "id": 1001,
  "title": "Login not working",
  "status": "RESOLVED",
  "priority": "HIGH",
  "updatedAt": "2024-12-03T16:00:00"
}
```

**Error Responses:**
- `400 Bad Request`: Invalid status value
- `404 Not Found`: Ticket doesn't exist
- `422 Unprocessable Entity`: Cannot transition from current status to requested status
- `500 Internal Server Error`: Server error

---

## Knowledge Base Endpoints

### Search Documentation
**GET** `/docs/search`

Searches API documentation using RAG (Retrieval-Augmented Generation). Returns most relevant documentation sections.

**Query Parameters:**
- `q` (string, required): Search query
- `limit` (integer, optional): Max results to return (default: 5, max: 20)

**Example Request:**
```
GET /docs/search?q=how%20to%20authenticate&limit=3
```

**Response (200 OK):**
```json
{
  "query": "how to authenticate",
  "results": [
    {
      "section": "Authentication",
      "relevance_score": 0.95,
      "content": "All endpoints require Bearer token authentication. Include Authorization header: Authorization: Bearer YOUR_API_TOKEN"
    },
    {
      "section": "API Keys",
      "relevance_score": 0.87,
      "content": "API keys can be generated from the dashboard. Navigate to Settings > API Keys and click Generate New Key."
    },
    {
      "section": "OAuth2",
      "relevance_score": 0.82,
      "content": "OAuth2 is supported for server-to-server authentication. Use the /auth/oauth endpoint with client credentials."
    }
  ]
}
```

**Error Responses:**
- `400 Bad Request`: Missing query parameter
- `401 Unauthorized`: Invalid authentication
- `500 Internal Server Error`: Search service unavailable

---

### Get All Documentation Sections
**GET** `/docs`

Retrieves all available documentation sections.

**Response (200 OK):**
```json
{
  "total": 15,
  "sections": [
    {
      "id": "auth",
      "title": "Authentication",
      "subsections": ["Bearer Token", "API Keys", "OAuth2"]
    },
    {
      "id": "tickets",
      "title": "Ticket Management",
      "subsections": ["Create", "Read", "Update", "Delete"]
    },
    {
      "id": "errors",
      "title": "Error Codes",
      "subsections": ["4xx Client Errors", "5xx Server Errors"]
    }
  ]
}
```

---

## Error Codes

### 400 Bad Request
Indicates a malformed request or invalid parameter.

**Common Causes:**
- Missing required fields in request body
- Invalid JSON format
- Query parameter out of valid range
- Invalid enum value (e.g., wrong status)

**Example:**
```json
{
  "error": "Bad Request",
  "message": "Title must be between 1 and 255 characters",
  "timestamp": "2024-12-03T10:30:00"
}
```

---

### 401 Unauthorized
Authentication failed or missing.

**Common Causes:**
- Missing Authorization header
- Expired token
- Invalid token format
- Revoked credentials

**Example:**
```json
{
  "error": "Unauthorized",
  "message": "Invalid or missing authentication token",
  "timestamp": "2024-12-03T10:30:00"
}
```

---

### 404 Not Found
Requested resource doesn't exist.

**Common Causes:**
- Ticket ID doesn't exist
- Documentation section not found
- Incorrect endpoint path

**Example:**
```json
{
  "error": "Not Found",
  "message": "Ticket with ID 9999 not found",
  "timestamp": "2024-12-03T10:30:00"
}
```

---

### 500 Internal Server Error
Server encountered an error.

**Common Causes:**
- Database connection failure
- RAG service unavailable
- Unexpected system error

**Example:**
```json
{
  "error": "Internal Server Error",
  "message": "An unexpected error occurred. Please try again later.",
  "timestamp": "2024-12-03T10:30:00"
}
```

---

## Rate Limiting

API calls are rate limited to prevent abuse.

**Limits:**
- 1000 requests per hour per API key
- 100 requests per minute per API key

**Headers:**
- `X-RateLimit-Limit`: Total requests allowed
- `X-RateLimit-Remaining`: Requests remaining
- `X-RateLimit-Reset`: Unix timestamp when limit resets

**Example Response Headers:**
```
X-RateLimit-Limit: 1000
X-RateLimit-Remaining: 847
X-RateLimit-Reset: 1701604800
```

When rate limit exceeded:
```
HTTP 429 Too Many Requests
Retry-After: 60
```

---

## Ticket Priority Levels

| Priority | SLA | Description |
|----------|-----|-------------|
| LOW | 7 days | Non-urgent, can wait |
| MEDIUM | 3 days | Standard support |
| HIGH | 1 day | Urgent, affects productivity |
| CRITICAL | 4 hours | System down, affects all users |

---

## Status Transitions

Valid ticket status transitions:

```
OPEN → IN_PROGRESS
OPEN → CLOSED (can close without work)
IN_PROGRESS → RESOLVED
IN_PROGRESS → OPEN (escalate back)
RESOLVED → CLOSED
RESOLVED → REOPENED (issue returns)
REOPENED → IN_PROGRESS
CLOSED → (terminal state)
```

---

## Webhooks

Subscribe to events when tickets are created, updated, or resolved.

**Webhook Events:**
- `ticket.created` - New ticket created
- `ticket.updated` - Ticket details changed
- `ticket.status_changed` - Status transition
- `ticket.resolved` - Ticket marked resolved

**Register Webhook:**
```
POST /webhooks
{
  "url": "https://your-domain.com/webhook",
  "events": ["ticket.created", "ticket.status_changed"]
}
```

---

## Code Examples

### Create Ticket (cURL)
```bash
curl -X POST https://api.supportai.local/v1/tickets \
  -H "Authorization: Bearer YOUR_API_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "API not responding",
    "description": "v1/tickets endpoint returns 503",
    "priority": "CRITICAL",
    "assignedTo": "incident-team"
  }'
```

### Search Documentation (cURL)
```bash
curl -X GET "https://api.supportai.local/v1/docs/search?q=rate%20limiting&limit=5" \
  -H "Authorization: Bearer YOUR_API_TOKEN"
```

### Create Ticket (Python)
```python
import requests

headers = {"Authorization": "Bearer YOUR_API_TOKEN"}
payload = {
    "title": "Export feature broken",
    "description": "Cannot export data to CSV",
    "priority": "HIGH",
    "assignedTo": "support-team-2"
}

response = requests.post(
    "https://api.supportai.local/v1/tickets",
    headers=headers,
    json=payload
)
print(response.json())
```

---

## Changelog

### Version 1.0.0 (2024-12-03)
- Initial API release
- Ticket management endpoints
- Documentation RAG search
- Authentication via Bearer tokens
- Rate limiting implemented
- Webhook support

---

## Support

For issues or questions:
- Email: support@supportai.local
- Documentation: https://docs.supportai.local
- Status Page: https://status.supportai.local
