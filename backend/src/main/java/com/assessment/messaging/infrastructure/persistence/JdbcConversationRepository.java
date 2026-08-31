package com.assessment.messaging.infrastructure.persistence;

import com.assessment.messaging.domain.Conversation;
import com.assessment.messaging.domain.ConversationRepository;
import com.assessment.messaging.domain.Message;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.assessment.messaging.domain.MessageStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

// JdbcTemplate, not JPA -- JPA's generated CRUD can't express the atomic UPDATE...RETURNING

@Repository
public class JdbcConversationRepository implements ConversationRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcConversationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Postgres driver refuses LocalDateTime for TIMESTAMPTZ -- requests OffsetDateTime, converts after
    private static LocalDateTime readCreatedAt(ResultSet rs) throws SQLException {
        return rs.getObject("created_at", OffsetDateTime.class).toLocalDateTime();
    }

    private static final RowMapper<Conversation> CONVERSATION_ROW_MAPPER = (rs, rowNum) -> Conversation.reconstruct(
            rs.getLong("id"), rs.getLong("user_a_id"), rs.getLong("user_b_id"),
            rs.getLong("last_seq"), readCreatedAt(rs), rs.getLong("user_a_last_read_seq"), rs.getLong("user_b_last_read_seq"));

    @Override
    public Conversation findById(Long conversationId) {
        String query = "SELECT id, user_a_id, user_b_id, last_seq, created_at ,user_a_last_read_seq, user_b_last_read_seq FROM conversations where id = ?";
        return jdbcTemplate.queryForObject(query, CONVERSATION_ROW_MAPPER, conversationId);
    }

    @Override
    public Conversation findOrCreateConversation(Long userAId, Long userBId) {
        // sorts the pair -- callers may pass ids in either order; without this, a
        // legitimate pair could misfire the constructor's self-chat rejection below
        Long a = Math.min(userAId, userBId);
        Long b = Math.max(userAId, userBId);

        // validating constructor runs first -- canonical ordering + self-chat rejected before touching the DB
        Conversation candidate = new Conversation(a, b);

        try {
            String insertSql = "INSERT INTO conversations (user_a_id, user_b_id, last_seq, user_a_last_read_seq, user_b_last_read_seq) VALUES (?, ?, 0, 0, 0) RETURNING id, created_at";
            RowMapper<Conversation> insertMapper = (rs, rowNum) -> Conversation.reconstruct(
                    rs.getLong("id"), candidate.getUserAId(), candidate.getUserBId(),
                    0L, readCreatedAt(rs),0L,0L);
            return jdbcTemplate.queryForObject(insertSql, insertMapper, candidate.getUserAId(), candidate.getUserBId());
        } catch (DataIntegrityViolationException conflict) {
            // same race class as message dedup -- catch the conflict and re-read instead of erroring
            String selectSql = "SELECT id, user_a_id, user_b_id, last_seq, created_at, user_a_last_read_seq, user_b_last_read_seq FROM conversations WHERE user_a_id = ? AND user_b_id = ?";
            return jdbcTemplate.queryForObject(selectSql, CONVERSATION_ROW_MAPPER, candidate.getUserAId(), candidate.getUserBId());
        }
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

    // single statement, no @Transactional needed -- nothing else must commit alongside it
    @Override
    public void markDelivered(Long conversationId, UUID clientMessageUuid) {
        String sql = "UPDATE messages SET status = 'DELIVERED' WHERE conversation_id = ? AND client_message_uuid = ?";
        jdbcTemplate.update(sql, conversationId, clientMessageUuid);
    }

    @Override
    public List<Message> findMessagesSince(Long conversationId, Long sinceSequenceNo) {
        String sql = "SELECT id, conversation_id, sender_id, content, sequence_no, status, client_message_uuid, created_at " +
                "FROM messages WHERE conversation_id = ? AND sequence_no > ? ORDER BY sequence_no";
        RowMapper<Message> rowMapper = (rs, rowNum) -> Message.reconstruct(
                rs.getLong("id"),
                rs.getLong("conversation_id"),
                rs.getLong("sender_id"),
                rs.getString("content"),
                rs.getLong("sequence_no"),
                MessageStatus.valueOf(rs.getString("status")),
                UUID.fromString(rs.getString("client_message_uuid")),
                readCreatedAt(rs));
        return jdbcTemplate.query(sql, rowMapper, conversationId, sinceSequenceNo);
    }

    @Override
    public void markReadUpTo(Long conversationId, Long userId, Long uptoSequenceNo) {
        String sql = """
                UPDATE conversations
                SET user_a_last_read_seq = CASE WHEN user_a_id = ? THEN GREATEST(user_a_last_read_seq, ?) ELSE user_a_last_read_seq END,
                    user_b_last_read_seq = CASE WHEN user_b_id = ? THEN GREATEST(user_b_last_read_seq, ?) ELSE user_b_last_read_seq END
                WHERE id = ?
                """;
        jdbcTemplate.update(sql, userId, uptoSequenceNo, userId, uptoSequenceNo, conversationId);
    }
}
