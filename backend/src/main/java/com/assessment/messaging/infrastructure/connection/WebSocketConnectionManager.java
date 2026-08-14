package com.assessment.messaging.infrastructure.connection;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// In-memory only, one JVM's session map -- doesn't survive a second backend instance
// (DESIGN.md 2.1). Pure infra: knows nothing about Message/Conversation, only sessions.
@Component
public class WebSocketConnectionManager {

    private final ConcurrentHashMap<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    // Second connection for the same user (e.g. a second tab) closes the old one first --
    // explicit last-writer-wins, not a silent Map.put overwrite that would leak the old
    // socket (DESIGN.md 1).
    public void register(Long userId, WebSocketSession newSession) {
        WebSocketSession previous = sessions.put(userId, newSession);
        if (previous != null && previous.isOpen() && !previous.getId().equals(newSession.getId())) {
            try {
                previous.close(CloseStatus.NORMAL.withReason("replaced by newer connection"));
            } catch (IOException e) {
                // best-effort -- if closing fails, the old session was likely already dead
            }
        }
    }

    // Only removes if the session passed in is still the one on record -- guards against
    // a stale afterConnectionClosed() callback removing a NEWER session that already
    // replaced this one via register() above.
    public void remove(Long userId, WebSocketSession session) {
        sessions.remove(userId, session);
    }

    public Optional<WebSocketSession> getSession(Long userId) {
        return Optional.ofNullable(sessions.get(userId));
    }

    public boolean isOnline(Long userId) {
        WebSocketSession session = sessions.get(userId);
        return session != null && session.isOpen();
    }
}
