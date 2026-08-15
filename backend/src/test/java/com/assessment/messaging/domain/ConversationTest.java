package com.assessment.messaging.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Plain JUnit, zero Spring context -- this is the proof for DESIGN.md's repeated claim
// that the ordering invariant is unit-testable without any framework in the loop.
class ConversationTest {

    @Test
    void appendMessage_incrementsSequenceAndAssignsToMessage() {
        Conversation conversation = new Conversation(1L, 2L);

        Message first = conversation.appendMessage(1L, "hello", UUID.randomUUID());
        Message second = conversation.appendMessage(2L, "hi back", UUID.randomUUID());

        assertThat(first.getSequenceNo()).isEqualTo(1L);
        assertThat(second.getSequenceNo()).isEqualTo(2L);
    }

    @Test
    void constructor_rejectsNullUserIds() {
        assertThatThrownBy(() -> new Conversation(null, 2L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Conversation(1L, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_rejectsSelfChat() {
        assertThatThrownBy(() -> new Conversation(1L, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("canonical pair ordering");
    }

    @Test
    void reconstruct_rebuildsWithoutValidation() {
        LocalDateTime createdAt = LocalDateTime.now();

        Conversation conversation = Conversation.reconstruct(99L, 1L, 2L, 47L, createdAt);

        assertThat(conversation.getId()).isEqualTo(99L);
        assertThat(conversation.getLastSequence()).isEqualTo(47L);
        assertThat(conversation.getCreatedAt()).isEqualTo(createdAt);
    }

    @Test
    void constructor_rejectsNonCanonicalOrder() {

        assertThatThrownBy(() -> new Conversation(2L, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("userAId must be less than userBId (canonical pair ordering, and rules out self-chat");

    }

}
