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
        // separate read from the write path below -- findById exists purely to know WHO
        // the other participant is for delivery routing, it plays no part in the atomic
        // sequence assignment, which appendMessage() does independently by conversationId
        Conversation conversation = conversationRepository.findById(conversationId);
        Long receiverId = conversation.getUserAId().equals(senderId)
                ? conversation.getUserBId()
                : conversation.getUserAId();

        Message message;
        try {
            message = conversationRepository.appendMessage(conversationId, senderId, content, clientMessageUuid);
        } catch (DataIntegrityViolationException duplicate) {
            // the DB's unique constraint on (conversation_id, client_message_uuid) caught
            // a retried send -- not a select-then-insert check (DESIGN.md 2.3). MVP
            // simplification: treat as already-handled and stop rather than fetching and
            // returning the original persisted message -- named here, not silently done.
            return null;
        }

        connectionManager.getSession(receiverId).ifPresent(session -> {
            try {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
            } catch (IOException e) {
                // push failed -- message already persisted as SENT, so this is NOT a
                // failed send. Swallowed deliberately: receiver catches up via
                // GET /messages?since= on reconnect (DESIGN.md 1), no active retry loop
                // (DESIGN.md 2.3). Rethrowing here would wrongly fail an already-successful
                // persist just because real-time delivery didn't land.
            }
        });

        return message;
    }

    // called when the RECEIVER's client sends an ACK frame back -- confirms the
    // message actually reached their client, not just that the server pushed to a
    // socket (DESIGN.md 1: "delivered" means client-acknowledged, not server-attempted)
    public void markDelivered(Long conversationId, Long ackerId, UUID clientMessageUuid) {
        conversationRepository.markDelivered(conversationId, clientMessageUuid);

        // the DB write alone is invisible to the ORIGINAL SENDER -- without pushing
        // something back to them, their UI has no way to ever learn the message was
        // delivered. ackerId is whoever just sent the ACK; the original sender is
        // necessarily the OTHER participant in this conversation.
        Conversation conversation = conversationRepository.findById(conversationId);
        Long originalSenderId = conversation.getUserAId().equals(ackerId)
                ? conversation.getUserBId()
                : conversation.getUserAId();

        connectionManager.getSession(originalSenderId).ifPresent(session -> {
            try {
                DeliveredNotification notification = new DeliveredNotification(conversationId, clientMessageUuid.toString());
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(notification)));
            } catch (IOException e) {
                // same reasoning as the push failure in execute() -- the DB state is
                // already correct, a failed real-time notification isn't a failed ACK
            }
        });
    }

    // "type" field lets the frontend distinguish this from a full Message push --
    // a real Message has no "type" property, this does
    public record DeliveredNotification(String type, Long conversationId, String clientMessageUuid) {
        public DeliveredNotification(Long conversationId, String clientMessageUuid) {
            this("DELIVERED", conversationId, clientMessageUuid);
        }
    }
}
