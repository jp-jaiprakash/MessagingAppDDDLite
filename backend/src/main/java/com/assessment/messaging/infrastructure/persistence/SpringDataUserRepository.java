package com.assessment.messaging.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataUserRepository extends JpaRepository<DomainUserEntity, Long> {
    Optional<DomainUserEntity> findByUsername(String userName);
}
