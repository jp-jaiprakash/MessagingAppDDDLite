package com.assessment.messaging.application;

import com.assessment.messaging.domain.Conversation;
import com.assessment.messaging.domain.ConversationRepository;
import com.assessment.messaging.infrastructure.connection.WebSocketConnectionManager;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Service
public class MarkConversationReadUseCase {

    private final ConversationRepository conversationRepository;
    private final WebSocketConnectionManager connectionManager;
    private final ObjectMapper objectMapper;

    public MarkConversationReadUseCase(ConversationRepository conversationRepository, WebSocketConnectionManager connectionManager, ObjectMapper objectMapper) {
        this.conversationRepository = conversationRepository;
        this.connectionManager = connectionManager;
        this.objectMapper = objectMapper;
    }

    public void execute(Long conversationId, Long senderId, Long uptoSequenceNo){
        Conversation conversation = conversationRepository.findById(conversationId);
        conversation.markRead(senderId, uptoSequenceNo);
        conversationRepository.markReadUpTo(conversationId,senderId, uptoSequenceNo);

        Long originalSenderId = conversation.otherParticipant(senderId);
        connectionManager.getSession(originalSenderId).ifPresent( session -> {
            try{
                ReadNotification readNotification = new ReadNotification(conversationId,uptoSequenceNo, senderId);
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(readNotification)));
            }
            catch(IOException ex){
                // best effort
            }
        });
    }

    public record ReadNotification(String type, Long convesationId, Long uptoSequenceNo){
        public ReadNotification(Long conversationId, Long uptoSequenceNo, Long readerId) {
            this("READ", conversationId, uptoSequenceNo);
        }
    }
}
