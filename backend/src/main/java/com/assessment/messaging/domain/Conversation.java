package com.assessment.messaging.domain;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
public class Conversation {

    private Long id;
    private Long userAId;
    private Long userBId;
    private Long lastSequence;
    private LocalDateTime createdAt;

    public Message appendMessage(Long senderId, String content, UUID clientUuid){
        this.lastSequence = this.lastSequence+ 1;
        return new Message(this.id, senderId, content, this.lastSequence, clientUuid);
    }

    public Conversation(Long userAId, Long userBId){
        if(userAId == null || userBId == null)
            throw new IllegalArgumentException("Both user ids are required");

        if(userAId >= userBId)
            throw new IllegalArgumentException("userAId must be less than userBId (canonical pair ordering, and rules out self-chat)");

        this.userAId= userAId;
        this.userBId = userBId;

        this.lastSequence = 0L;
    }

    public static Conversation reconstruct(Long id, Long userAId, Long userBId, Long lastSequence, LocalDateTime createdAt){
        return new Conversation(id,userAId,userBId,lastSequence,createdAt);
    }

    private Conversation(Long id, Long userAId, Long userBId, Long lastSequence, LocalDateTime createdAt){
        this.lastSequence=lastSequence;
        this.id=id;
        this.userBId=userBId;
        this.userAId=userAId;
        this.createdAt=createdAt;
    }

}
