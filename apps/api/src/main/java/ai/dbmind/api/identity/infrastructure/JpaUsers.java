package ai.dbmind.api.identity.infrastructure;

import ai.dbmind.api.identity.application.Users;
import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.User;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adapter: implements the {@link Users} port with JPA. */
@Repository
class JpaUsers implements Users {

    private final UserJpaRepository repository;
    private final EntityManager entityManager;

    JpaUsers(UserJpaRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return repository.findById(id).map(UserEntity::toDomain);
    }

    @Override
    public Optional<User> findByEmail(EmailAddress email) {
        return repository.findByEmail(email.value()).map(UserEntity::toDomain);
    }

    @Override
    public void add(User user) {
        // persist, not save: ids are assigned by the domain, so save() would first SELECT to decide.
        entityManager.persist(UserEntity.from(user));
    }

    @Override
    public void update(User user) {
        repository.findById(user.id())
                .orElseThrow(() -> new IllegalStateException("User does not exist: " + user.id()))
                .copyFrom(user);
    }
}
