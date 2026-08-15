package com.assessment.messaging.application;

import com.assessment.messaging.domain.Conversation;
import com.assessment.messaging.domain.ConversationRepository;
import com.assessment.messaging.domain.Message;
import com.assessment.messaging.infrastructure.connection.WebSocketConnectionManager;
import tools.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;

import java.io.IOException;
import java.util.UUID;

@Service
public class SendMessageUseCase {

    private final ConversationRepository conversationRepository;
    private final WebSocketConnectionManager connectionManager;
    private final ObjectMapper objectMapper;

    public SendMessageUseCase(ConversationRepository conversationRepository,
                               WebSocketConnectionManager connectionManager,
                               ObjectMapper objectMapper) {
        this.conversationRepository = conversationRepository;
        this.connectionManager = connectionManager;
        this.objectMapper = objectMapper;
    }

    public Message execute(Long conversationId, Long senderId, String content, UUID clientMessageUuid) {
        // findById here is only to learn the OTHER participant for routing -- appendMessage() assigns the sequence independently
        Conversation conversation = conversationRepository.findById(conversationId);
        Long receiverId = conversation.getUserAId().equals(senderId)
                ? conversation.getUserBId()
                : conversation.getUserAId();

        Message message;
        try {
            message = conversationRepository.appendMessage(conversationId, senderId, content, clientMessageUuid);
        } catch (DataIntegrityViolationException duplicate) {
            // DB's unique constraint caught a retried send -- returns null instead of the original message (known MVP simplification)
            return null;
        }

        connectionManager.getSession(receiverId).ifPresent(session -> {
            try {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
            } catch (IOException e) {
                // push failure isn't a failed send -- message is already persisted; receiver catches up via reconnect
            }
        });

        return message;
    }

    // fires when the RECEIVER's client ACKs -- "delivered" means client-acknowledged, not just server-pushed
    public void markDelivered(Long conversationId, Long ackerId, UUID clientMessageUuid) {
        conversationRepository.markDelivered(conversationId, clientMessageUuid);

        // notifies the ORIGINAL sender, not the acker -- the DB write alone is invisible to them otherwise
        Conversation conversation = conversationRepository.findById(conversationId);
        Long originalSenderId = conversation.getUserAId().equals(ackerId)
                ? conversation.getUserBId()
                : conversation.getUserAId();

        connectionManager.getSession(originalSenderId).ifPresent(session -> {
            try {
                DeliveredNotification notification = new DeliveredNotification(conversationId, clientMessageUuid.toString());
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(notification)));
            } catch (IOException e) {
                // same reasoning as execute()'s push failure -- DB state is already correct
            }
        });
    }

    // "type" field distinguishes this from a real Message push, which has none
    public record DeliveredNotification(String type, Long conversationId, String clientMessageUuid) {
        public DeliveredNotification(Long conversationId, String clientMessageUuid) {
            this("DELIVERED", conversationId, clientMessageUuid);
        }
    }
}
