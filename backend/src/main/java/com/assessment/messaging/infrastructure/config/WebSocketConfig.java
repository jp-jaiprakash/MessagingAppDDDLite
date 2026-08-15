package com.assessment.messaging.infrastructure.config;

import com.assessment.messaging.interfaces.ws.HandShakeAuthInterceptor;
import com.assessment.messaging.interfaces.ws.MessagingWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final MessagingWebSocketHandler messagingWebSocketHandler;
    private final HandShakeAuthInterceptor handShakeAuthInterceptor;

    public WebSocketConfig(MessagingWebSocketHandler messagingWebSocketHandler, HandShakeAuthInterceptor handShakeAuthInterceptor) {
        this.messagingWebSocketHandler = messagingWebSocketHandler;
        this.handShakeAuthInterceptor = handShakeAuthInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(messagingWebSocketHandler, "/ws")
                .addInterceptors(handShakeAuthInterceptor)
                .setHandshakeHandler(new JwtEchoingHandshakeHandler())
                .setAllowedOrigins("*");
    }
}
