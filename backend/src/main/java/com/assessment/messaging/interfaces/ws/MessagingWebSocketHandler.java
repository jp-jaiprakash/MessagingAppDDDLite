package com.assessment.messaging.interfaces.ws;

import com.assessment.messaging.application.MarkConversationReadUseCase;
import com.assessment.messaging.application.SendMessageUseCase;
import com.assessment.messaging.infrastructure.connection.WebSocketConnectionManager;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
public class MessagingWebSocketHandler extends TextWebSocketHandler {

    private final WebSocketConnectionManager connectionManager;
    private final SendMessageUseCase sendMessageUseCase;

    private final MarkConversationReadUseCase markConversationReadUseCase;
    private final ObjectMapper objectMapper;


    public MessagingWebSocketHandler(WebSocketConnectionManager connectionManager, SendMessageUseCase sendMessageUseCase, MarkConversationReadUseCase markConversationReadUseCase, ObjectMapper objectMapper) {
        this.connectionManager = connectionManager;
        this.sendMessageUseCase = sendMessageUseCase;
        this.markConversationReadUseCase = markConversationReadUseCase;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session){
        Long userId = (Long) session.getAttributes().get("userId");
        connectionManager.register(userId, session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        Long senderId = (Long) session.getAttributes().get("userId");

        WsFrame frame = objectMapper.readValue(message.getPayload(), WsFrame.class);

        switch (frame.type()) {
            case "MESSAGE" -> sendMessageUseCase.execute(frame.conversationId(), senderId, frame.content(), frame.clientMessageUuid());
            case "ACK" -> sendMessageUseCase.markDelivered(frame.conversationId(), senderId, frame.clientMessageUuid());
            case "READ" -> markConversationReadUseCase.execute(frame.conversationId(), senderId, frame.uptoSequenceNo());
            default -> {
                // unrecognized frame type -- ignored, not an error worth failing the connection over
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get("userId");
        connectionManager.remove(userId, session);
    }


}
