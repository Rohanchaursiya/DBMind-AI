package ai.dbmind.api.workspace.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.workspace.api.WorkspaceRole;
import org.junit.jupiter.api.Test;

class WorkspaceModelTest {

    @Test
    void strongerRolesIncludeWeakerOnes() {
        assertThat(WorkspaceRole.OWNER.includes(WorkspaceRole.ADMIN)).isTrue();
        assertThat(WorkspaceRole.ADMIN.includes(WorkspaceRole.ADMIN)).isTrue();
        assertThat(WorkspaceRole.MEMBER.includes(WorkspaceRole.ADMIN)).isFalse();
        assertThat(WorkspaceRole.VIEWER.includes(WorkspaceRole.VIEWER)).isTrue();
        assertThat(WorkspaceRole.VIEWER.includes(WorkspaceRole.MEMBER)).isFalse();
    }

    @Test
    void namesAreTrimmedAndBounded() {
        assertThat(WorkspaceName.of("  Payments  ").value()).isEqualTo("Payments");
        assertThatThrownBy(() -> WorkspaceName.of("   ")).isInstanceOf(InvalidWorkspaceNameException.class);
        assertThatThrownBy(() -> WorkspaceName.of("x".repeat(81))).isInstanceOf(InvalidWorkspaceNameException.class);
    }
}
