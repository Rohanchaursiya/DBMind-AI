package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.EmailAddress;
import ai.dbmind.api.identity.domain.User;
import java.util.Optional;
import java.util.UUID;

/** Port: user storage. */
public interface Users {

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(EmailAddress email);

    void add(User user);

    void update(User user);
}
