package com.assessment.messaging.interfaces.ws;

import java.util.UUID;

// unified shape for MESSAGE and ACK frames -- content is unused for ACK
public record WsFrame(String type, Long conversationId, String content, UUID clientMessageUuid, Long uptoSequenceNo) {
}
