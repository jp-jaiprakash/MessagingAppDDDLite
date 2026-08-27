package com.assessment.messaging.infrastructure.persistence;

import com.assessment.messaging.domain.DomainUser;
import com.assessment.messaging.domain.DomainUserRepository;
import com.assessment.messaging.domain.UsernameAlreadyTakenException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaDomainUserRepository implements DomainUserRepository {

    private final SpringDataUserRepository springDataUserRepository;

    public JpaDomainUserRepository(SpringDataUserRepository springDataUserRepository) {
        this.springDataUserRepository = springDataUserRepository;
    }

    @Override
    public Optional<DomainUser> findByUserName(String userName) {
        Optional<DomainUserEntity> domainUserEntity = springDataUserRepository.findByUsername(userName);
        return domainUserEntity.map(this::toDomain);
    }

    @Override
    public DomainUser create(String username, String email) throws UsernameAlreadyTakenException {
        DomainUserEntity entity = new DomainUserEntity(username, email);
        try {
            DomainUserEntity saved = springDataUserRepository.save(entity);
            return toDomain(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new UsernameAlreadyTakenException(username);
        }

    }

    private DomainUser toDomain(DomainUserEntity e) {
        return DomainUser.reconstruct(e.getId(), e.getUsername(), e.getEmail(), e.getCreatedAt());

    }

}
