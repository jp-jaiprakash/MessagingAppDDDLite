package com.assessment.messaging.infrastructure.config;

import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

import java.util.List;

// echoes back whatever subprotocol the client offered -- it carries the JWT here, not a
// real protocol name, and RFC 6455 requires the server to select one or the browser fails the connection
public class JwtEchoingHandshakeHandler extends DefaultHandshakeHandler {

    @Override
    protected String selectProtocol(List<String> requestedProtocols, WebSocketHandler webSocketHandler) {
        return (requestedProtocols == null || requestedProtocols.isEmpty()) ? null : requestedProtocols.get(0);
    }
}
