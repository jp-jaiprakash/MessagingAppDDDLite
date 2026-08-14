package com.assessment.messaging.domain;

import java.util.UUID;

public interface ConversationRepository {

    Conversation findById(Long conversationId);

    Message appendMessage(Long conversationId, Long senderId, String content, UUID clientMessageUuid);

    // by (conversationId, clientMessageUuid), not the server-generated message id --
    // the client already knows the uuid it generated, no round trip needed to learn an
    // id it was never given back
    void markDelivered(Long conversationId, UUID clientMessageUuid);
}
