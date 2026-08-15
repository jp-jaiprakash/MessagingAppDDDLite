package com.assessment.messaging.domain;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

// plain IDs, not object references -- keeps Messaging decoupled from User/Auth and out of JPA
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

    // trusted, no-validation path -- only reachable from reconstruct() below, same
    // pattern as Conversation's private constructor + static factory
    private Message(Long id, Long conversationId, Long senderId, String content, Long sequenceNo,
                     MessageStatus status, UUID clientMessageUUID, LocalDateTime createdAt) {
        this.id = id;
        this.conversationId = conversationId;
        this.senderId = senderId;
        this.content = content;
        this.sequenceNo = sequenceNo;
        this.status = status;
        this.clientMessageUUID = clientMessageUUID;
        this.createdAt = createdAt;
    }

    // used by the repository to rebuild a Message already validated once, when it was
    // first created -- lets status be anything (e.g. DELIVERED), not forced to SENT
    public static Message reconstruct(Long id, Long conversationId, Long senderId, String content, Long sequenceNo,
                                       MessageStatus status, UUID clientMessageUUID, LocalDateTime createdAt) {
        return new Message(id, conversationId, senderId, content, sequenceNo, status, clientMessageUUID, createdAt);
    }

}
