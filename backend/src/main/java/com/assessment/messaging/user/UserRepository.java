package com.assessment.messaging.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    // backs GET /users?search= -- PLAN_MVP.md
    List<User> findByUsernameContainingIgnoreCase(String query);
}
