package com.assessment.messaging.domain;

import java.util.List;
import java.util.UUID;

public interface ConversationRepository {

    Conversation findById(Long conversationId);

    // insert-and-catch-conflict, not select-then-insert (same race class as message
    // dedup) -- validates via the public Conversation constructor first, so canonical
    // ordering + self-chat rejection actually run before anything hits the DB
    Conversation findOrCreateConversation(Long userAId, Long userBId);

    Message appendMessage(Long conversationId, Long senderId, String content, UUID clientMessageUuid);

    // by (conversationId, clientMessageUuid), not the server-generated message id --
    // the client already knows the uuid it generated, no round trip needed to learn an
    // id it was never given back
    void markDelivered(Long conversationId, UUID clientMessageUuid);

    // sinceSequenceNo = 0 for full history, or the client's last-seen sequence number
    // for reconnect catch-up -- same query serves both (DESIGN.md 1)
    List<Message> findMessagesSince(Long conversationId, Long sinceSequenceNo);
}
