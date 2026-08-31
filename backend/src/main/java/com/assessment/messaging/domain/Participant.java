package com.assessment.messaging.domain;

import lombok.Getter;

@Getter
public class Participant {

    private final Long userId;
    private Long lastReadSequence;


    public Participant(Long userId) {
        if(userId == null){
            throw new IllegalArgumentException("userId cannot be null");
        }
        this.userId = userId;
        this.lastReadSequence=0L;
    }

    public static  Participant reconstruct(Long userId, Long lastReadSequence){
        return new Participant(userId,lastReadSequence);
    }

    private Participant(Long userId, Long lastReadSequence){
       this.userId = userId;
       this.lastReadSequence = lastReadSequence;
    }

    public void markReadUpTo(Long sequenceNo){
        if(sequenceNo != null && sequenceNo > this.lastReadSequence){
            this.lastReadSequence = sequenceNo;
        }
    }
}
