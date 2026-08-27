# Real-Time 1:1 Messaging App

A real-time 1:1 messaging web app — backend built on Spring Boot with a hand-rolled WebSocket connection manager (no STOMP, no messaging framework), React/TypeScript frontend, Postgres for persistence.

## Running it

**Docker Compose (recommended):**
```bash
docker compose up -d
```
Backend on `http://localhost:8067`, frontend on `http://localhost:5173`, Postgres on `5433`.

**Locally, outside Docker:**
```bash
./start_local.sh   # starts Postgres, backend, and frontend together
./stop.sh          # stops all three
```

## Architecture at a glance

- **Domain layer** (`backend/.../domain/`) — plain Java, zero Spring/JPA imports, enforced by an ArchUnit test. `Conversation` is the aggregate root and the only thing that can assign a message's sequence number.
- **Infrastructure layer** — `JdbcConversationRepository` uses raw `JdbcTemplate` (not Spring Data JPA) specifically so the sequence-number increment can be one atomic SQL statement (`UPDATE ... RETURNING`), not a read-then-write race.
- **WebSocket layer** — raw `TextWebSocketHandler`, a hand-built `ConcurrentHashMap`-based connection registry, and a custom handshake handler, since the JWT rides in the `Sec-WebSocket-Protocol` header (never a query param, to avoid proxy/load-balancer logging) rather than a normal HTTP header browsers won't let you set on a WS handshake.
- **Frontend** — plain `useState`/`useRef`/`useEffect`, no state management library, one WebSocket connection per logged-in session (not per conversation).

## How a message actually gets delivered

```mermaid
sequenceDiagram
    actor A as Sender (Browser)
    participant BE as Backend
    participant DB as Postgres
    actor B as Receiver (Browser)

    Note over A,BE: Auth: JWT carried via Sec-WebSocket-Protocol header, not a query param
    A->>BE: WebSocket handshake + JWT
    BE->>BE: validate JWT, reject handshake if invalid
    BE-->>A: 101 Switching Protocols

    A->>BE: MESSAGE frame {conversationId, content, clientMessageUuid}
    Note over A: shown locally immediately (optimistic UI) -- backend never echoes it back to its own sender
    BE->>DB: UPDATE conversations SET last_seq = last_seq + 1 WHERE id = ? RETURNING last_seq
    DB-->>BE: new sequence number, assigned atomically
    BE->>DB: INSERT INTO messages (status = SENT)

    alt Receiver currently connected
        BE->>B: push MESSAGE frame
        B->>B: render message
        B->>BE: ACK frame {conversationId, clientMessageUuid}
        BE->>DB: UPDATE messages SET status = DELIVERED
        BE->>A: push DELIVERED notification
        A->>A: checkmark flips: SENT (✓) -> DELIVERED (✓✓)
    else Receiver offline
        Note over BE,B: message stays SENT -- receiver catches up via GET /messages on reconnect,<br/>which also sends the ACK retroactively
    end
```

**The one invariant this whole design protects:** two messages in the same conversation can never claim the same position. The atomic `UPDATE ... RETURNING` above is why — the database, not application code, serializes concurrent senders.

## What's ours vs. what's the framework's

The brief's core requirement: the actual messaging mechanism has to be self-built, not a framework doing the whole thing with a UI wrapped around it. Here's exactly where that line sits — Spring's contribution stops at "you now have an open socket," everything about who's connected, where a message goes, and whether it arrived is hand-built on top of it.

```mermaid
flowchart TB
    subgraph Framework["Spring WebSocketHandler provides -- thin transport only"]
        A["HTTP to WebSocket handshake<br/>RFC 6455 upgrade, frame masking/parsing, fragmentation"]
    end

    subgraph Ours["Hand-built -- this is the 'core feature' being evaluated"]
        B["Connection registry<br/>ConcurrentHashMap&lt;userId, session&gt;"]
        C["Routing: find the recipient's live session"]
        G["Custom wire protocol<br/>MESSAGE / ACK / DELIVERED frames"]
        D["Ordering invariant<br/>atomic UPDATE ... RETURNING, not read-then-write"]
        E["Dedup<br/>unique constraint + insert-and-catch-conflict"]
        F["Delivery tracking<br/>SENT to DELIVERED only on client ACK, not server push"]
    end

    A -->|"raw open socket -- nothing more"| B
    B --> C --> G
    G --> D
    G --> E
    G --> F

    style Framework fill:#f3f4f6,stroke:#9ca3af,color:#374151
    style Ours fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
```

Everything in the grey box is generic RFC 6455 plumbing — the same handshake and frame format any WebSocket library implements, with zero messaging-specific logic in it. Everything in the blue box is specific to *this* app and didn't come from any library: knowing who's online, deciding where a message goes, guaranteeing it's ordered and not duplicated, and knowing the difference between "the server pushed it" and "the other person actually got it."

## DDD-lite layering

Borrows DDD's organizing ideas (aggregates, ubiquitous language, domain isolated from infrastructure) without the full ceremony — no CQRS, no event sourcing, one aggregate. The payoff is a single dependency direction that makes the ordering invariant testable with zero Spring context, and keeps `Conversation` free to move into its own service later without dragging JPA or WebSocket code with it.

```mermaid
flowchart TB
    IF["Interface / API layer<br/>WebSocketHandler, REST controllers"]
    APP["Application layer<br/>SendMessageUseCase -- orchestrates, decides nothing itself"]
    DOM["Domain layer<br/>Conversation, Message, MessageStatus -- plain Java, zero Spring/JPA imports"]
    INFRA["Infrastructure layer<br/>JdbcConversationRepository, WebSocketConnectionManager"]

    IF --> APP
    APP --> DOM
    INFRA -.->|"implements the interface Domain defines"| DOM

    style DOM fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    style IF fill:#f3f4f6,stroke:#9ca3af,color:#374151
    style APP fill:#f3f4f6,stroke:#9ca3af,color:#374151
    style INFRA fill:#f3f4f6,stroke:#9ca3af,color:#374151
```

The arrow that matters is the dotted one: **Infrastructure depends on Domain, never the reverse.** `ConversationRepository` is an interface *defined in* the domain layer, naming only domain concepts (no SQL, no JPA) — `JdbcConversationRepository` implements it from the infrastructure side. This is what lets `Conversation`'s ordering invariant be unit-tested with a plain `new Conversation(...)` and no database at all.

## What's deliberately not built (named, not missed)

- Heartbeat/timeout on WebSocket sessions — an abruptly-dead connection (crash, sleep, network drop) isn't detected.
- Backpressure / bounded outbound queue per connection.
- Presence is polled (every 4s), not pushed.
- JWT isn't re-validated for the life of an already-open socket.
- Token lives in `sessionStorage`, not `localStorage` — survives a refresh, clears when the tab closes, same known XSS exposure as `localStorage` either way (an `HttpOnly` cookie would remove that, at the cost of redesigning the WS handshake auth itself).

Each of these has a specific fix in mind, not just "would need more time" — happy to go into any of them.

## Four real bugs, found and fixed while building this

Not hypotheticals — the actual error, the actual root cause, the actual fix, each found by checking real system state rather than guessing.

**1. WebSocket showed "disconnected" on both sides, even though the handshake looked fine.** Backend logs showed nothing wrong, and the raw HTTP handshake returned `101 Switching Protocols` successfully. Testing the handshake directly and inspecting the response headers showed `Sec-WebSocket-Protocol` — the header carrying the JWT — was never being echoed back. Per RFC 6455, if a client offers a subprotocol and the server's response doesn't select one, the browser is required to fail the connection client-side, even though the HTTP exchange itself succeeded. Fixed with a small custom `HandshakeHandler` that echoes back whatever the client offered.

**2. The canonical-ordering invariant rejected legitimate conversations, not just self-chat.** `userAId >= userBId` was meant to catch self-chat, but a caller passing two different users' IDs in the "wrong" numeric order tripped the same check — the sort step that should have normalized the pair before validating was missing. Fixed by sorting inside the repository method itself, so it's safe regardless of what order any caller passes the two IDs in.

**3. The Postgres JDBC driver refused to convert `TIMESTAMPTZ` into `LocalDateTime`.** Not an application bug — the driver enforces this deliberately, since `LocalDateTime` carries no timezone offset and silently dropping one would be a real correctness issue. Fixed by requesting `OffsetDateTime` from the driver and converting to `LocalDateTime` after, in one shared helper used by every row mapper.

**4. Delivery status could get permanently stuck at `SENT`, even after the receiver had genuinely seen the message.** Found by querying the database directly rather than trusting the UI: some messages showed `DELIVERED`, proving the acknowledgment path worked — but others didn't, revealing that the ACK-on-receipt logic only fired for messages received live, never for messages loaded via history catch-up. Fixed by having the catch-up load path send the same acknowledgment the live path already did.
