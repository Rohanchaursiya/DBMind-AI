package ai.dbmind.api.workspace.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface WorkspaceJpaRepository extends JpaRepository<WorkspaceEntity, UUID> {

    @Query("""
            select count(w) > 0 from WorkspaceEntity w
            where w.organizationId = :organizationId and lower(w.name) = lower(:name)
              and (:excluding is null or w.id <> :excluding)""")
    boolean nameExists(UUID organizationId, String name, UUID excluding);

    @Query("""
            select w, m from WorkspaceEntity w, WorkspaceMemberEntity m
            where m.workspaceId = w.id and m.userId = :userId
            order by w.createdAt, w.id""")
    List<Object[]> findWithRoleByUser(UUID userId);
}
