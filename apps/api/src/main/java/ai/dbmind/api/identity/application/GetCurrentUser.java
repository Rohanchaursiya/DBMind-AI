package ai.dbmind.api.identity.application;

import ai.dbmind.api.identity.domain.SessionExpiredException;
import ai.dbmind.api.identity.domain.User;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetCurrentUser {

    private final Users users;

    GetCurrentUser(Users users) {
        this.users = users;
    }

    /** The user behind a valid access token. Fails if the account no longer exists. */
    @Transactional(readOnly = true)
    public User handle(UUID userId) {
        return users.findById(userId).orElseThrow(SessionExpiredException::new);
    }
}
