package com.assessment.messaging.domain;

import java.util.Optional;

public interface DomainUserRepository {

    Optional<DomainUser> findByUserName(String userName);


    DomainUser create(String username, String email) throws UsernameAlreadyTakenException;
}
