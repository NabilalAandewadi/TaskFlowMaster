# TaskFlow — Task Tracking & Team Collaboration API

A production-ready REST API built with **Java 17 + Spring Boot 3** for managing tasks, teams, comments, attachments, and real-time notifications across collaborative engineering teams.

---

## Table of Contents

1. [Features](#features)
2. [Tech Stack](#tech-stack)
3. [Architecture Overview](#architecture-overview)
4. [Project Structure](#project-structure)
5. [Getting Started](#getting-started)
   - [Prerequisites](#prerequisites)
   - [Run with Docker Compose](#run-with-docker-compose)
   - [Run Locally (without Docker)](#run-locally-without-docker)
6. [Configuration](#configuration)
7. [API Reference](#api-reference)
8. [WebSocket / Real-time Notifications](#websocket--real-time-notifications)
9. [AI Task Description Generation](#ai-task-description-generation)
10. [Running Tests](#running-tests)
11. [Design Decisions](#design-decisions)
12. [User Story Coverage](#user-story-coverage)

---

## Features

| Category | Details |
|---|---|
| **Auth** | JWT access + refresh tokens, BCrypt password hashing, register/login/logout |
| **Users** | Profile view & partial update, password change |
| **Tasks** | Full CRUD, priority levels, due dates, status transitions, overdue detection |
| **Filtering** | Filter by status, sort by any field, paginated results |
| **Search** | Full-text search across task title and description |
| **Teams** | Create teams, invite/remove members, owner-controlled access |
| **Assignment** | Assign tasks to team members, re-assign |
| **Comments** | Threaded per-task comments, edit & delete (author only) |
| **Attachments** | File upload/download per task, 10 MB limit |
| **Notifications** | Persisted + real-time WebSocket push (STOMP/SockJS) |
| **AI Assistant** | Claude-powered task description & title generation |
| **API Docs** | Swagger UI at `/swagger-ui.html`, OpenAPI 3 spec at `/api-docs` |

---

## Tech Stack

- **Java 17** — modern language features (records, text blocks, sealed types)
- **Spring Boot 3.2** — auto-configuration, embedded Tomcat
- **Spring Security 6** — stateless JWT authentication
- **Spring Data JPA / Hibernate** — ORM with auditing
- **PostgreSQL 16** — primary database
- **H2** — in-memory database for tests
- **Spring WebSocket (STOMP)** — real-time notification channel
- **JJWT 0.12** — JWT creation and validation
- **Lombok** — boilerplate reduction
- **SpringDoc OpenAPI 2** — auto-generated interactive API docs
- **Maven** — dependency management & build
- **Docker / Docker Compose** — containerised local development

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────┐
│                     REST Clients / Frontend              │
└────────────────────────────┬────────────────────────────┘
                             │ HTTP / WebSocket
┌────────────────────────────▼────────────────────────────┐
│              Spring Boot Application (Port 8080)         │
│                                                         │
│  ┌──────────────┐  ┌──────────────┐  ┌───────────────┐  │
│  │ Controllers  │  │   Services   │  │  Repositories │  │
│  │              │→ │              │→ │  (Spring Data)│  │
│  │ Auth         │  │ AuthService  │  │               │  │
│  │ Users        │  │ UserService  │  │  UserRepo     │  │
│  │ Tasks        │  │ TaskService  │  │  TaskRepo     │  │
│  │ Teams        │  │ TeamService  │  │  TeamRepo     │  │
│  │ Comments     │  │ CommentSvc   │  │  CommentRepo  │  │
│  │ Attachments  │  │ Attachment   │  │  Attachment   │  │
│  │ Notifications│  │ Notification │  │  Notification │  │
│  │ AI           │  │ AiService    │  │  Repo         │  │
│  └──────────────┘  └──────────────┘  └───────────────┘  │
│                                                         │
│  ┌──────────────────────────────────────────────────┐   │
│  │            Security Layer (JWT Filter)            │   │
│  └──────────────────────────────────────────────────┘   │
│                                                         │
│  ┌──────────────────┐   ┌──────────────────────────┐   │
│  │  WebSocket Broker │   │  Anthropic Claude API    │   │
│  │  (STOMP/SockJS)  │   │  (AI description gen)    │   │
│  └──────────────────┘   └──────────────────────────┘   │
└────────────────────────────┬────────────────────────────┘
                             │
              ┌──────────────▼──────────────┐
              │       PostgreSQL 16          │
              │  users, tasks, teams,        │
              │  comments, attachments,      │
              │  notifications               │
              └─────────────────────────────┘
```

---

## Project Structure

```
taskflow/
├── src/
│   ├── main/
│   │   ├── java/com/taskflow/
│   │   │   ├── TaskFlowApplication.java        # Entry point
│   │   │   ├── config/                         # Security, WebSocket, OpenAPI, AppConfig
│   │   │   ├── controller/                     # REST controllers
│   │   │   ├── dto/
│   │   │   │   ├── request/                    # Inbound payloads
│   │   │   │   └── response/                   # Outbound DTOs + ApiResponse wrapper
│   │   │   ├── exception/                      # Custom exceptions + global handler
│   │   │   ├── model/                          # JPA entities
│   │   │   ├── repository/                     # Spring Data JPA interfaces
│   │   │   ├── security/                       # JWT provider, filter, UserPrincipal
│   │   │   ├── service/impl/                   # Business logic
│   │   │   └── util/                           # UserMapper
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/com/taskflow/
│       │   ├── AuthServiceTest.java
│       │   ├── TaskServiceTest.java
│       │   └── controller/AuthControllerIntegrationTest.java
│       └── resources/
│           └── application-test.properties     # H2 test config
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── .gitignore
└── pom.xml
```

---

## Getting Started

### Prerequisites

- **Docker Desktop** 24+ (recommended path — no local JDK needed)
- OR **JDK 17+** and **Maven 3.9+** and **PostgreSQL 16**

### Run with Docker Compose

```bash
# 1. Clone the repository
git clone https://github.com/your-username/taskflow.git
cd taskflow

# 2. Copy and configure environment variables
cp .env.example .env
# Edit .env — at minimum set a strong JWT_SECRET
# Optionally add ANTHROPIC_API_KEY for AI features

# 3. Build and start all services
docker compose up --build

# API is now available at:
#   http://localhost:8080
#   Swagger UI: http://localhost:8080/swagger-ui.html
#   OpenAPI JSON: http://localhost:8080/api-docs
```

### Run Locally (without Docker)

```bash
# 1. Ensure PostgreSQL is running and create the database
createdb taskflow_db

# 2. Set environment variables (or export from .env)
export DB_USERNAME=postgres
export DB_PASSWORD=your_password
export JWT_SECRET=your-long-random-secret

# 3. Build and run
./mvnw spring-boot:run
```

---

## Configuration

All settings are controlled by environment variables (see `.env.example`):

| Variable | Description | Default |
|---|---|---|
| `DB_USERNAME` | PostgreSQL username | `postgres` |
| `DB_PASSWORD` | PostgreSQL password | `password` |
| `JWT_SECRET` | HMAC-SHA256 signing key (min 32 chars) | *(insecure default — change in prod)* |
| `ANTHROPIC_API_KEY` | Claude API key for AI features | *(empty — AI disabled)* |
| `UPLOAD_DIR` | Directory for file attachment storage | `./uploads` |
| `ALLOWED_ORIGINS` | CORS allowed origins (comma-separated) | `http://localhost:3000` |

---

## API Reference

Interactive docs are available at **`http://localhost:8080/swagger-ui.html`** once the server is running. Click **Authorize** and paste your JWT to test secured endpoints.

### Authentication

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/auth/register` | Create a new account |
| `POST` | `/api/auth/login` | Login; returns access + refresh token |
| `POST` | `/api/auth/refresh?refreshToken=...` | Obtain new access token |
| `POST` | `/api/auth/logout` | Logout (client discards tokens) |

### Users

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/users/me` | Get current user profile |
| `PATCH` | `/api/users/me` | Update profile (fullName, bio, avatarUrl, password) |
| `GET` | `/api/users/{id}` | Get any user by ID |

### Tasks

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/tasks` | Create a task |
| `GET` | `/api/tasks/{id}` | Get task by ID |
| `GET` | `/api/tasks/my?status=TODO` | Tasks assigned to me (filterable) |
| `GET` | `/api/tasks/teams/{teamId}?status=IN_PROGRESS` | Team tasks (filterable) |
| `GET` | `/api/tasks/search?q=login&teamId=1&status=TODO` | Full-text search |
| `PATCH` | `/api/tasks/{id}` | Update task (partial) |
| `PATCH` | `/api/tasks/{id}/complete` | Mark as completed |
| `PATCH` | `/api/tasks/{id}/assign/{userId}` | Assign to a user |
| `DELETE` | `/api/tasks/{id}` | Delete task |

**Task status values:** `TODO`, `IN_PROGRESS`, `IN_REVIEW`, `COMPLETED`, `CANCELLED`  
**Priority values:** `LOW`, `MEDIUM`, `HIGH`, `URGENT`

### Teams

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/teams` | Create a team |
| `GET` | `/api/teams` | List my teams |
| `GET` | `/api/teams/{id}` | Get team details |
| `POST` | `/api/teams/{id}/members/{userId}` | Add member (owner only) |
| `DELETE` | `/api/teams/{id}/members/{userId}` | Remove member (owner only) |
| `DELETE` | `/api/teams/{id}` | Archive team (owner only) |

### Comments

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/tasks/{taskId}/comments` | Add comment |
| `GET` | `/api/tasks/{taskId}/comments` | List comments |
| `PUT` | `/api/tasks/{taskId}/comments/{id}` | Edit comment (author only) |
| `DELETE` | `/api/tasks/{taskId}/comments/{id}` | Delete comment (author only) |

### Attachments

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/tasks/{taskId}/attachments` | Upload file (multipart/form-data, field: `file`) |
| `GET` | `/api/tasks/{taskId}/attachments` | List attachments |
| `GET` | `/api/attachments/{id}/download` | Download file |
| `DELETE` | `/api/attachments/{id}` | Delete file (uploader only) |

### Notifications

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/notifications` | List notifications (newest first) |
| `GET` | `/api/notifications/unread-count` | Get unread count |
| `PATCH` | `/api/notifications/mark-all-read` | Mark all as read |
| `PATCH` | `/api/notifications/{id}/read` | Mark one as read |

### AI Assistant

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/ai/generate-description` | Generate task title + description from a prompt |

**Request body:**
```json
{
  "prompt": "add OAuth2 Google login to the mobile app",
  "context": "React Native fintech app, Sprint 14"
}
```

**Response:**
```json
{
  "success": true,
  "data": {
    "title": "Implement OAuth2 Google Login for Mobile App",
    "description": "Integrate Google OAuth2 authentication into the React Native application to allow users to sign in with their Google accounts. This involves configuring the OAuth client, handling the token exchange on the backend, and persisting the linked identity. Completing this reduces friction in the onboarding flow and increases sign-up conversion."
  }
}
```

---

## WebSocket / Real-time Notifications

Connect using **STOMP over SockJS** at `ws://localhost:8080/ws`.

```javascript
import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

const client = new Client({
  webSocketFactory: () => new SockJS('http://localhost:8080/ws'),
  connectHeaders: { Authorization: 'Bearer <your_jwt>' },
  onConnect: () => {
    // Subscribe to personal notification queue
    client.subscribe('/user/queue/notifications', (message) => {
      const notification = JSON.parse(message.body);
      console.log('New notification:', notification);
    });
  },
});

client.activate();
```

**Notification payload shape:**
```json
{
  "id": 42,
  "title": "New task assigned",
  "message": "Alice assigned you: \"Fix login bug\"",
  "type": "TASK_ASSIGNED",
  "referenceId": 99,
  "read": false,
  "createdAt": "2025-04-04T10:30:00"
}
```

**Notification types:** `TASK_ASSIGNED`, `TASK_UPDATED`, `TASK_COMPLETED`, `COMMENT_ADDED`, `TEAM_INVITE`, `MENTION`

---

## Running Tests

```bash
# Unit + integration tests (uses H2 in-memory database)
./mvnw test

# With coverage report
./mvnw verify

# Single test class
./mvnw test -Dtest=AuthServiceTest
```

---

## Design Decisions

### Stateless JWT Authentication
Access tokens expire in 24 hours; refresh tokens in 7 days. In production, add a Redis-backed token blacklist to support true logout invalidation.

### Consistent API Envelope
Every endpoint returns `ApiResponse<T>` with `success`, `message`, `data`, and `timestamp` fields, making client-side handling uniform across the board.

### Async Notifications
`NotificationService.sendNotification()` is `@Async` — it runs in a separate thread pool so it never adds latency to the task mutation that triggered it.

### File Storage
Attachments are stored on the local filesystem under `UPLOAD_DIR`. For production, swap `AttachmentService` internals for AWS S3 / GCS by replacing `Files.copy()` with the relevant SDK — the controller and DTO layers don't need to change.

### AI Integration
`AiService` calls the Anthropic `/v1/messages` endpoint via `RestTemplate`. The feature is gracefully disabled when `ANTHROPIC_API_KEY` is not set — the endpoint returns a clear `400` explaining the missing configuration rather than failing silently.

### Pagination
All list endpoints accept Spring's `Pageable` (via `?page=0&size=20&sort=createdAt,desc`) so clients can implement virtual scrolling or traditional paging without additional work.

---

## User Story Coverage

| # | Story | Endpoint |
|---|-------|----------|
| 1 | Create account | `POST /api/auth/register` |
| 2 | Secure login | `POST /api/auth/login` |
| 3 | View & update profile | `GET/PATCH /api/users/me` |
| 4 | Create task with title, description, due date | `POST /api/tasks` |
| 5 | View tasks assigned to me | `GET /api/tasks/my` |
| 6 | Mark task as completed | `PATCH /api/tasks/{id}/complete` |
| 7 | Assign task to team member | `PATCH /api/tasks/{id}/assign/{userId}` |
| 8 | Filter tasks by status | `GET /api/tasks/my?status=COMPLETED` |
| 9 | Search tasks by title/description | `GET /api/tasks/search?q=...` |
| 10 | Add comments and attachments | `POST /api/tasks/{id}/comments`, `POST /api/tasks/{id}/attachments` |
| 11 | Create team and invite members | `POST /api/teams`, `POST /api/teams/{id}/members/{userId}` |
| 12 | Secure logout | `POST /api/auth/logout` |
| 13 | Real-time notifications | WebSocket `/user/queue/notifications` |
| 14 | AI-generated task descriptions | `POST /api/ai/generate-description` |
