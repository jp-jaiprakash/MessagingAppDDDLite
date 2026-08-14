package com.assessment.messaging.infrastructure.persistence;

/**
 * we need to implement UPDATE...RETURNING
 * raw SQL, full control over atomic statement + the insert, wrapped in one @TRansactional method rathher than
 * @Entity-mapped JPA repo for Converstaion/Message
 *
 * User, by contrast has no invariant worth protecting - plain uniquness, already enforced by DB constraint
 */
public class JdbcConversationRepository {
}
