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

## What's deliberately not built (named, not missed)

- Heartbeat/timeout on WebSocket sessions — an abruptly-dead connection (crash, sleep, network drop) isn't detected.
- Backpressure / bounded outbound queue per connection.
- Presence is polled (every 4s), not pushed.
- JWT isn't re-validated for the life of an already-open socket.
- Token lives only in memory on the frontend — refreshing the page ends the session, a deliberate tradeoff against `localStorage`'s XSS exposure.

Each of these has a specific fix in mind, not just "would need more time" — happy to go into any of them.
