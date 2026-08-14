package com.assessment.messaging.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// Plain JPA entity -- User has no invariant to protect, uniqueness is DB-enforced
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(unique = true)
    private String email;

    // DB default now() is authoritative -- not set from Java
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public User(String username, String email) {
        this.username = username;
        this.email = email;
    }
}
