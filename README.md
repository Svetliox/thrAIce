# ThrAIce

**A deterministic control plane for AI agent tool execution**

ThrAIce is an experimental security gateway that mediates all interactions between AI agents and external tools, APIs, or services. It enforces explicit authorization, audits every action, and ensures that no agent can execute tools without passing through a controlled evaluation path.

This project was built to explore how AI agents can be safely governed when they need to interact with real systems.

---

## What This Project Is

ThrAIce is a **control layer** for AI agent execution — not an AI framework, not an orchestration library, and not a prompt engineering system.

It implements:

- **Agent identity management** with OAuth2-style client credentials
- **Tool registry** defining external APIs and authentication requirements  
- **Policy engine** with explicit ALLOW/DENY authorization rules
- **Execution gateway** as the single enforced path for tool invocation
- **Audit system** logging every authentication, authorization, and execution event
- **Multi-project isolation** with role-based access control (RBAC)

The architecture enforces a trust boundary: agents authenticate, request tool execution, pass through policy evaluation, and — only if explicitly allowed — execute the tool through the gateway. No direct agent-to-tool communication is possible.

---

## Why This Project Exists

When AI agents can invoke arbitrary tools, the security model breaks down. Traditional approaches rely on prompt-based guardrails, which are inherently unreliable.

This project started from a simple question:  
**How do you build a system where AI agent tool execution is secure by default, not by suggestion?**

The answer explored here is to treat agents as untrusted workloads and route every action through a deterministic control plane.

ThrAIce was an attempt to design a minimal but strict enforcement layer — one that assumes agent behavior cannot be trusted and that all actions must be mediated, evaluated, and logged.

---

## Core Design Principles

- **Default deny** — no action is permitted unless explicitly allowed by policy
- **Single gateway** — all tool execution passes through one controlled entry point  
- **No bypass paths** — agents cannot communicate directly with tools
- **Deterministic evaluation** — policy decisions are rule-based, not heuristic
- **Full observability** — every decision and execution is logged to the audit trail
- **Workload identity** — agents authenticate using client credentials (clientId + clientSecret)

---

## What Was Built

The following capabilities have been implemented:

### Agent Identity System
- OAuth2-style client credential authentication (clientId + hashed clientSecret)
- JWT token issuance with agent_id, project_id, and roles embedded as claims
- API key rotation with secret expiration and lifecycle management
- Agent status control (ACTIVE, DISABLED, DELETED)
- Multi-tenant project isolation

### Tool Registry
- Tool definitions with HTTP method, URL, timeout, and input schema
- Encrypted authentication configuration storage (API_KEY, BEARER, BASIC auth types)
- Schema validation for tool input payloads
- Connection testing to validate tool reachability
- Soft-delete lifecycle management

### Policy Engine
- Direct agent-to-tool policy mappings (ALLOW or DENY)
- Role-based tool policies with condition expressions
- JWT claim-based policy evaluation (agent_id, project_id, roles)
- Constraint expression evaluation for conditional authorization
- Policy administration APIs for runtime configuration

### Execution Gateway
- Single controlled execution path for all tool invocations
- Policy evaluation orchestration before execution
- HTTP tool executor with encrypted authentication injection
- Request size limits, timeout handling, and outbound URL validation
- JSON and binary response support with content-type detection
- Execution result capture and structured error handling

### Audit System
- Event logging for AUTHENTICATION, AUTHORIZATION, EXECUTION_START, EXECUTION_SUCCESS, EXECUTION_FAILURE, TOOL_CALL, TOOL_TIMEOUT, and SYSTEM_ERROR
- Fail-open design with in-memory buffering (execution continues even if audit writes fail)
- Metadata masking for sensitive fields
- Query API with time-range filtering and request trace lookup
- Retention defaults (24-hour query window, 7-day max range)

### Administrative APIs
- Admin authentication with username/password login and JWT bearer tokens
- Role management (create, list, update, delete, status control)
- Policy matrix administration (agent-tool and role-tool policies)
- Audit log querying with filters and trace correlation

### User Interface
- React-based administrative console
- Agent, tool, role, and policy management screens
- Audit log viewer with filtering
- Execution playground for testing agent + tool interactions
- OpenAPI type generation for type-safe frontend-backend communication

### Java SDK
- Client library for agent tool execution
- Error categorization (AUTHENTICATION, AUTHORIZATION, EXECUTION, NETWORK, TIMEOUT, VALIDATION)
- Structured response handling with metadata and execution trace IDs

---

## Architecture

The system enforces a strict execution flow:

```
┌─────────────┐
│  AI Agent   │  (clientId + clientSecret)
└──────┬──────┘
       │
       │ 1. Authenticate
       ▼
┌─────────────┐
│  Auth API   │  → Issues JWT with agent_id, project_id, roles
└──────┬──────┘
       │
       │ 2. Request tool execution (JWT + toolId + payload)
       ▼
┌─────────────────────┐
│  Execution Gateway  │
└──────┬──────────────┘
       │
       │ 3. Evaluate policies
       ▼
┌─────────────────┐
│  Policy Engine  │  → ALLOW or DENY based on agent-tool + role-tool policies
└──────┬──────────┘
       │
       │ 4. If ALLOW → execute tool
       ▼
┌──────────────────┐
│  Tool Executor   │  → Injects encrypted auth, calls external HTTP API
└──────┬───────────┘
       │
       │ 5. Log all events
       ▼
┌───────────────┐
│  Audit System │  → Immutable log of authentication, authorization, execution
└───────────────┘
```

**Key architectural invariants:**
- The gateway is the **only** execution path — no agent can invoke tools directly
- Policy evaluation happens **before** execution — denied requests never reach external systems  
- Audit logging is **fail-open** — execution continues even if logging fails, preventing audit system outages from breaking agent workflows
- Authentication is **workload-based** — agents use client credentials, not user sessions

---

## Security Model

### Authentication
- Agents authenticate using OAuth2 client credentials (clientId + clientSecret)
- Secrets are hashed (BCrypt) and never stored in plaintext
- JWTs are issued with short expiration times (configurable TTL)
- Tokens embed agent_id, project_id, and roles for stateless authorization

### Authorization
- **Default deny** — all tool access is blocked unless explicitly permitted by policy
- Policy evaluation checks both direct agent-tool policies and role-based policies
- Policies support ALLOW or DENY effects with optional condition expressions
- Authorization decisions are deterministic and do not rely on AI model behavior

### Execution Isolation
- Each tool execution is scoped to a single project (multi-tenant isolation)
- Encrypted authentication configuration ensures credentials are not exposed in logs or APIs
- Outbound URL validation prevents SSRF-style attacks on localhost or internal IPs
- Request/response size limits prevent resource exhaustion

### Audit Trail
- Every authentication, authorization, and execution event is logged
- Events include agent_id, project_id, tool_id, policy decision, execution outcome, and timestamp
- Logs are designed to be immutable (conceptually) — they serve as the system of record for compliance
- Metadata masking prevents sensitive payload data from appearing in logs

---

## Technology Stack

### Backend
- **Java 25** + **Spring Boot 4.0.6**  
- **PostgreSQL 16** (persistence for agents, tools, policies, audit events)
- **Liquibase** (schema migration and dev seed data)
- **MapStruct** (entity-DTO mapping)
- **Lombok** (boilerplate reduction)
- **SpringDoc OpenAPI** (Swagger UI for API documentation)

### Frontend
- **React 19** + **TypeScript 6**
- **Vite 8** (build tool)
- **React Router 7** (routing)
- **React Hook Form** + **Zod** (form handling and validation)
- **Axios** + **TanStack Query** (API client and caching)
- **OpenAPI TypeScript** (generated types from backend OpenAPI spec)

### Infrastructure
- **Docker Compose** (PostgreSQL container for local development)
- **Maven multi-module** (modular architecture: common, auth, agents, tools, policies, gateway, audit, sdk-java, server)

---

## Getting Started

### Prerequisites
- Java 25+
- Node.js 20+ (for frontend)
- Docker (for PostgreSQL)
- Maven 3.9+

### Start the System

**1. Start PostgreSQL:**
```powershell
docker compose up -d
```

**2. Run the backend server:**
```powershell
# Run with dev profile to seed sample data
./mvnw.cmd -pl server spring-boot:run -Dspring-boot.run.profiles=dev
```

**3. Run the frontend UI:**
```powershell
cd thraice-ui
npm install
npm run dev
```

**4. Access the system:**
- **Backend API**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **Frontend UI**: http://localhost:5173

---

## Development Seed Data

When running the server with the `dev` profile, Liquibase loads sample data for testing:

### Agents
- `11111111-1111-1111-1111-111111111111` – **Demo Agent** (ACTIVE)
- `22222222-2222-2222-2222-222222222222` – **Sandbox Agent** (ACTIVE)
- `33333333-3333-3333-3333-333333333333` – **Disabled Agent** (DISABLED)

### Tools
- `aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa` – **HTTPBin Anything** (POST `https://httpbin.org/anything`)
- `bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb` – **Postman Echo** (POST `https://postman-echo.com/post`)
- `cccccccc-cccc-cccc-cccc-cccccccccccc` – **JSONPlaceholder Posts** (POST `https://jsonplaceholder.typicode.com/posts`)
- `dddddddd-dddd-dddd-dddd-dddddddddddd` – **HTTPBin HTML** (GET `https://httpbin.org/html`)

### Policies
- Demo Agent → HTTPBin Anything: **ALLOW**
- Demo Agent → JSONPlaceholder Posts: **DENY**
- Sandbox Agent → JSONPlaceholder Posts: **ALLOW**

### Audit Events
- Sample request traces are pre-seeded so the audit log and policy matrix have initial data.

### Testing the Gateway

1. Rotate the API key for **Demo Agent** via the UI or API
2. Copy the returned `apiKey` (format: `ak_<id>.<secret>`)
3. Use the API key to authenticate and request tool execution:

```bash
curl -X POST http://localhost:8080/api/v1/gateway/execute \
  -H "Authorization: Bearer <YOUR_JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "toolId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
    "input": {"message": "hello"}
  }'
```

The gateway will:
- Validate the JWT
- Check if the agent is allowed to execute the tool (policy evaluation)
- If ALLOW → execute the tool and return the result
- If DENY → return 403 Forbidden with policy decision details
- Log all events to the audit trail


## Use Cases Explored

This system was designed to handle scenarios where AI agents need:

1. **Controlled external API access** — agents invoke tools, but only if authorized
2. **Multi-agent coordination** — multiple agents with different permission levels
3. **Compliance and audit trails** — every action is logged for governance
4. **Least-privilege execution** — agents only get access to the specific tools they need
5. **Safe experimentation** — agents can be tested in a sandbox without risk of unauthorized actions

---

## Non-Goals

ThrAIce is **not**:

- A production enterprise platform
- A full AI ecosystem or model hosting service
- A framework for building AI agents
- An orchestration library for multi-step workflows
- A prompt engineering or guardrail system
- A managed service or SaaS offering

It is a focused experimental system exploring **control-plane architecture for agent tool execution**.

---

## Project Status

This project is a **completed experimental system**. It demonstrates a working implementation of deterministic policy-based control for AI agents.

The codebase is:
- Functionally complete for the core use case
- Suitable for learning, demonstration, and architecture exploration
- Not actively developed as a product
- Not supported for production workloads

The project achieved its goal: proving that AI agent tool execution can be governed through a strict, deterministic control plane.

---

## Lessons Learned

Key insights from building this system:

1. **Mediated execution works** — routing all tool calls through a gateway is practical and enforceable
2. **Policy evaluation must be fast** — the gateway is on the critical path, so policy decisions need to complete in milliseconds
3. **Fail-open audit design is critical** — if logging blocks execution, the system becomes fragile
4. **Encrypted credentials require careful key management** — storing tool authentication safely is non-trivial
5. **JWT-based workload identity scales well** — stateless authentication avoids session management complexity

---

## License

Apache 2.0

---

## Acknowledgments

This project was built to explore a specific question about AI safety and control. It is offered as-is for educational and research purposes.

If you are building production AI systems with tool execution, the patterns demonstrated here — mediated execution, explicit authorization, and audit logging — may be useful reference points.

