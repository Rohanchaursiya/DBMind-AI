package ai.dbmind.api.workspace.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

interface WorkspaceMemberJpaRepository extends JpaRepository<WorkspaceMemberEntity, WorkspaceMemberEntity.Key> {}
