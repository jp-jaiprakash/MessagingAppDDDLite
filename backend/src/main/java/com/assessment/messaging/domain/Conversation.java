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

    private Participant participantA;
    private Participant participantB;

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

        this.participantA = new Participant(userAId);
        this.participantB = new Participant(userBId);

    }

    public static Conversation reconstruct(Long id, Long userAId, Long userBId, Long lastSequence, LocalDateTime createdAt, Long userALastReadSeq, Long userBLastSeq){

        return new Conversation(id,userAId,userBId,lastSequence,createdAt, userALastReadSeq, userBLastSeq);
    }

    private Conversation(Long id, Long userAId, Long userBId, Long lastSequence, LocalDateTime createdAt, Long userALastSeq, Long userBLastSeq){
        this.lastSequence=lastSequence;
        this.id=id;
        this.userBId=userBId;
        this.userAId=userAId;
        this.createdAt=createdAt;
        this.participantA = Participant.reconstruct(userAId, userALastSeq);
        this.participantB= Participant.reconstruct(userBId, userBLastSeq);

    }

    public void markRead(Long userId, Long uptoSequenceNo) {
        if (uptoSequenceNo > this.lastSequence) {
            throw new IllegalArgumentException("cannot read past the last message");
        }
        participantFor(userId).markReadUpTo(uptoSequenceNo);
    }

    private Participant participantFor(Long userId) {
        if (participantA.getUserId().equals(userId)) return participantA;
        if (participantB.getUserId().equals(userId)) return participantB;
        throw new IllegalArgumentException("user " + userId + " is not in this conversation");
    }

    public Long otherParticipant(Long userId) {
        return userAId.equals(userId) ? userBId : userAId;
    }



}
