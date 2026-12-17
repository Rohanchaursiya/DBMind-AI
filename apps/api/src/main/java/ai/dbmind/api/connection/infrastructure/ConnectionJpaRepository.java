package ai.dbmind.api.connection.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ConnectionJpaRepository extends JpaRepository<ConnectionEntity, UUID> {

    Optional<ConnectionEntity> findByWorkspaceIdAndId(UUID workspaceId, UUID id);

    @Query("select c from ConnectionEntity c where c.workspaceId = :workspaceId order by lower(c.name), c.id")
    List<ConnectionEntity> findAllInWorkspace(UUID workspaceId);

    @Query("""
            select count(c) > 0 from ConnectionEntity c
            where c.workspaceId = :workspaceId and lower(c.name) = lower(:name)
              and (:excluding is null or c.id <> :excluding)""")
    boolean nameExists(UUID workspaceId, String name, UUID excluding);
}
