package com.assessment.messaging.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MessageTest {

    @Test
    void constructor_rejectsBlankContent() {
        assertThatThrownBy(() -> new Message(1L, 1L, "  ", 1L, UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Message(1L, 1L, null, 1L, UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_rejectsMissingSenderId() {
        assertThatThrownBy(() -> new Message(1L, null, "hi", 1L, UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Message(1L, 0L, "hi", 1L, UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void statusDefaultsToSent() {
        Message message = new Message(1L, 1L, "hi", 1L, UUID.randomUUID());

        assertThat(message.getStatus()).isEqualTo(MessageStatus.SENT);
    }

    @Test
    void constructorRejectsMissingClientMessageUuid(){
        assertThatThrownBy( () -> new Message(1L, 1L, "hi", 1L, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

}
