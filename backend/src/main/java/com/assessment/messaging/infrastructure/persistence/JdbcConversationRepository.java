package com.assessment.messaging.infrastructure.persistence;

import com.assessment.messaging.domain.Conversation;
import com.assessment.messaging.domain.ConversationRepository;
import com.assessment.messaging.domain.Message;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

// JdbcTemplate, not JPA -- JPA's generated CRUD can't express the atomic UPDATE...RETURNING

@Repository
public class JdbcConversationRepository implements ConversationRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcConversationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Conversation findById(Long conversationId) {
        String query = "SELECT id, user_a_id, user_b_id, last_seq, created_at FROM conversations where id = ?";
        RowMapper<Conversation> rowMapper = (rs, rowNum) -> Conversation.reconstruct(rs.getLong("id"), rs.getLong("user_a_id"),rs.getLong("user_b_id"),rs.getLong("last_seq"), rs.getObject("created_at", LocalDateTime.class));
        return jdbcTemplate.queryForObject(query, rowMapper, conversationId);
    }

    @Override
    @Transactional
    public Message appendMessage(Long conversationId, Long senderId, String content, UUID clientMessageUuid) {
        String updateQuery = "UPDATE conversations SET last_seq = last_seq + 1 where id = ? RETURNING last_seq";
        Long newSequenceNo = jdbcTemplate.queryForObject(updateQuery, Long.class, conversationId);

        Message  message = new Message(conversationId, senderId, content, newSequenceNo, clientMessageUuid);

        String insertSql = "INSERT into messages ( conversation_id, sender_id, content, sequence_no, status, client_message_uuid) values (?,?,?,?,?,?) ";
        jdbcTemplate.update(insertSql,
                message.getConversationId(),
                message.getSenderId(),
                message.getContent(),
                message.getSequenceNo(),
                message.getStatus().name(),
                message.getClientMessageUUID());
        return message;
    }

    // single statement, no @Transactional needed -- nothing else has to commit
    // alongside this one, same reasoning as findById staying untransactional
    @Override
    public void markDelivered(Long conversationId, UUID clientMessageUuid) {
        String sql = "UPDATE messages SET status = 'DELIVERED' WHERE conversation_id = ? AND client_message_uuid = ?";
        jdbcTemplate.update(sql, conversationId, clientMessageUuid);
    }
}
