package com.assessment.messaging.domain;

import java.util.UUID;

public interface ConversationRepository {

    Conversation findById(Long conversationId);

    Message appendMessage(Long conversationId, Long senderId, String content, UUID clientMessageUuid);
}
