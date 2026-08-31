package com.assessment.messaging.domain;

import java.util.List;
import java.util.UUID;

public interface ConversationRepository {

    Conversation findById(Long conversationId);

    // insert-and-catch-conflict, not select-then-insert -- same race class as message dedup
    Conversation findOrCreateConversation(Long userAId, Long userBId);

    Message appendMessage(Long conversationId, Long senderId, String content, UUID clientMessageUuid);

    // keyed by clientMessageUuid, not the server id -- the client never learns that id back
    void markDelivered(Long conversationId, UUID clientMessageUuid);

    // sinceSequenceNo = 0 for full history, or last-seen for reconnect catch-up
    List<Message> findMessagesSince(Long conversationId, Long sinceSequenceNo);

    void markReadUpTo(Long conversationId, Long userId, Long uptoSequenceNo);

}
