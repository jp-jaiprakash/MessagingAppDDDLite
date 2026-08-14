package com.assessment.messaging.interfaces.ws;

import com.assessment.messaging.infrastructure.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.jspecify.annotations.Nullable;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
public class HandShakeAuthInterceptor implements HandshakeInterceptor {

    private final JwtService jwtService;

    public HandShakeAuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {

        String token = request.getHeaders().getFirst("Sec-WebSocket-Protocol");
        if(token==null)
            return false;

        try{
            Long userId = jwtService.validateAndExtractUserId(token);
            attributes.put("userId", userId);
        }catch (JwtException ex){
            return false;
        }

        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, @Nullable Exception exception) {

    }
}
