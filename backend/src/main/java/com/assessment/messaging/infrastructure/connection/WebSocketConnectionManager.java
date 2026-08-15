package com.assessment.messaging.infrastructure.connection;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// in-memory only, one JVM's session map -- doesn't survive a second backend instance
@Component
public class WebSocketConnectionManager {

    private final ConcurrentHashMap<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    // second connection for the same user closes the old one first -- avoids a silent Map.put leak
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

    // removes only if the session passed in is still current -- guards a stale close callback evicting a newer session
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
