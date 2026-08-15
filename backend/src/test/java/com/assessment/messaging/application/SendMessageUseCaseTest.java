package com.assessment.messaging.application;

import com.assessment.messaging.domain.Conversation;
import com.assessment.messaging.domain.ConversationRepository;
import com.assessment.messaging.domain.Message;
import com.assessment.messaging.infrastructure.connection.WebSocketConnectionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.socket.WebSocketSession;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Application layer -- Stage 5 of the DDD exercise says this class should contain zero
// rules of its own, only sequencing. These tests check exactly that: does it call the
// right things in the right order, not "is the ordering invariant correct" (that's
// ConversationTest's job).
@ExtendWith(MockitoExtension.class)
class SendMessageUseCaseTest {

    @Mock
    ConversationRepository conversationRepository;
    @Mock
    WebSocketConnectionManager connectionManager;
    @Mock
    ObjectMapper objectMapper;

    SendMessageUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new SendMessageUseCase(conversationRepository, connectionManager, objectMapper);
    }

    @Test
    void execute_pushesToReceiver_whenOnline() throws Exception {
        Conversation conversation = new Conversation(1L, 2L);
        UUID clientUuid = UUID.randomUUID();
        Message persisted = conversation.appendMessage(1L, "hi", clientUuid);

        when(conversationRepository.findById(10L)).thenReturn(conversation);
        when(conversationRepository.appendMessage(10L, 1L, "hi", clientUuid)).thenReturn(persisted);
        WebSocketSession receiverSession = mock(WebSocketSession.class);
        when(connectionManager.getSession(2L)).thenReturn(Optional.of(receiverSession));
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        Message result = useCase.execute(10L, 1L, "hi", clientUuid);

        assertThat(result).isEqualTo(persisted);
        verify(receiverSession).sendMessage(any());
    }

    @Test
    void execute_doesNotThrow_whenReceiverOffline() {
        Conversation conversation = new Conversation(1L, 2L);
        UUID clientUuid = UUID.randomUUID();
        Message persisted = conversation.appendMessage(1L, "hi", clientUuid);

        when(conversationRepository.findById(10L)).thenReturn(conversation);
        when(conversationRepository.appendMessage(10L, 1L, "hi", clientUuid)).thenReturn(persisted);
        when(connectionManager.getSession(2L)).thenReturn(Optional.empty());

        Message result = useCase.execute(10L, 1L, "hi", clientUuid);

        assertThat(result).isEqualTo(persisted);
        // no verify on objectMapper/sendMessage -- the point of this test is that
        // NOTHING there gets touched, and nothing throws, when the receiver's offline
    }

    @Test
    void markDelivered_updatesStatusAndNotifiesOriginalSender() throws Exception {
        Conversation conversation = new Conversation(1L, 2L);
        UUID clientUuid = UUID.randomUUID();

        when(conversationRepository.findById(10L)).thenReturn(conversation);
        WebSocketSession senderSession = mock(WebSocketSession.class);
        when(connectionManager.getSession(1L)).thenReturn(Optional.of(senderSession));
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        // ackerId = 2L -- the RECEIVER just acked, so the notification should go to
        // the OTHER participant (userId 1L), not back to whoever sent the ack
        useCase.markDelivered(10L, 2L, clientUuid);

        verify(conversationRepository).markDelivered(10L, clientUuid);
        verify(senderSession).sendMessage(any());
    }

    @Test
    void execute_dedup_returnsNullOnConflict(){
        Conversation conversation = new Conversation(1L, 2L);
        UUID clientId = UUID.randomUUID();

        when(conversationRepository.findById(10L)).thenReturn(conversation);

        when(conversationRepository.appendMessage(10L, 1L,"hi", clientId))
                .thenThrow(new DataIntegrityViolationException("duplicate client_message_uuid"));

        Message result = useCase.execute(10L, 1L, "hi", clientId);

        assertThat(result).isEqualTo(null);
    }

}
