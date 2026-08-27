package com.assessment.messaging.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name="users")
@Getter
@NoArgsConstructor
public class DomainUserEntity {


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

    public DomainUserEntity(String username, String email) {
        this.username = username;
        this.email = email;
    }
}
