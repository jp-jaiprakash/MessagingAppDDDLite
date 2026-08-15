package com.assessment.messaging.infrastructure.config;

import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

import java.util.List;

// Sec-WebSocket-Protocol carries the JWT here, not a real subprotocol name (DESIGN.md:
// handshake header, not a query param). Spring's default protocol selection only echoes
// back a value if the WebSocketHandler implements SubProtocolCapable with a FIXED list
// of known protocol names (e.g. "stomp") -- doesn't fit a per-connection dynamic token.
// Echo back whatever the client offered instead: per RFC 6455, if the client offers a
// subprotocol and the server's response selects none, the browser is required to fail
// the connection client-side even though the raw HTTP handshake looks fine.
public class JwtEchoingHandshakeHandler extends DefaultHandshakeHandler {

    @Override
    protected String selectProtocol(List<String> requestedProtocols, WebSocketHandler webSocketHandler) {
        return (requestedProtocols == null || requestedProtocols.isEmpty()) ? null : requestedProtocols.get(0);
    }
}
