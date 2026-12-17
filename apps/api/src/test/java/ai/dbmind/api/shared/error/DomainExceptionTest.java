package ai.dbmind.api.shared.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class DomainExceptionTest {

    @Test
    void carriesCodeAndCategory() {
        var ex = new NotFoundException("workspace.not_found", "Workspace not found.");

        assertThat(ex.code()).isEqualTo("workspace.not_found");
        assertThat(ex.category()).isEqualTo(ErrorCategory.NOT_FOUND);
    }

    @Test
    void rejectsCodesWithoutAModulePrefix() {
        assertThatThrownBy(() -> new ConflictException("Duplicate", "x"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
