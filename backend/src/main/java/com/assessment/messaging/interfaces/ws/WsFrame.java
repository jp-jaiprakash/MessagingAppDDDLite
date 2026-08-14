package com.assessment.messaging.interfaces.ws;

import java.util.UUID;

// unified incoming frame shape -- covers both MESSAGE and ACK types with one record,
// avoiding any dependency on unknown-property strictness config (content is unused/null
// for ACK frames)
public record WsFrame(String type, Long conversationId, String content, UUID clientMessageUuid) {
}
