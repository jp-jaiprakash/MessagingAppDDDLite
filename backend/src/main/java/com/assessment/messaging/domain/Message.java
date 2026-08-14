package com.assessment.messaging.domain;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

// senderId/conversationId are plain IDs, not User/Conversation references -- keeps Messaging
// decoupled from the User/Auth bounded context and out of JPA transitively
@Getter
public class Message {

    private Long id;
    private Long conversationId;
    private Long senderId;
    private String content;
    private Long sequenceNo;
    private MessageStatus status;
    private UUID clientMessageUUID;
    private LocalDateTime createdAt;

    public Message(Long conversationId, Long senderId, String content, Long sequenceNo, UUID clientMessageUUID) {
        if (content == null || content.isBlank())
            throw new IllegalArgumentException("Message content cannot be blank");

        if (senderId == null || senderId == 0L)
            throw new IllegalArgumentException("senderId is required");

        if (clientMessageUUID == null)
            throw new IllegalArgumentException("clientMessageUUID is required");

        this.conversationId = conversationId;
        this.senderId = senderId;
        this.content = content;
        this.sequenceNo = sequenceNo;
        this.clientMessageUUID = clientMessageUUID;
        this.status = MessageStatus.SENT;
    }

}
