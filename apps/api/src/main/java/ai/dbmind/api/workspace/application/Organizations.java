package ai.dbmind.api.workspace.application;

import ai.dbmind.api.workspace.domain.Organization;
import java.util.Optional;
import java.util.UUID;

/** Port: organizations. */
public interface Organizations {

    void add(Organization organization);

    Optional<Organization> findCreatedBy(UUID userId);
}
