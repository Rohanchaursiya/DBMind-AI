package ai.dbmind.api.connection.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.dbmind.api.connection.domain.ConnectionSecret;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TinkCredentialVaultTest {

    @TempDir
    Path dir;

    @Test
    void sealsAndOpensBothSecretKinds() throws Exception {
        var vault = new TinkCredentialVault(new CredentialProperties(dir.resolve("keyset.json"), true));
        UUID id = UUID.randomUUID();

        var sealed = vault.seal(id, new ConnectionSecret.Password("s3cret-pw"));
        assertThat(new String(sealed.ciphertext(), StandardCharsets.ISO_8859_1)).doesNotContain("s3cret-pw");
        assertThat(vault.open(id, sealed)).isEqualTo(new ConnectionSecret.Password("s3cret-pw"));

        var uri = new ConnectionSecret.ConnectionString("mongodb://u:p@h/db");
        assertThat(vault.open(id, vault.seal(id, uri))).isEqualTo(uri);
    }

    @Test
    void aSealedSecretOnlyOpensForItsOwnConnection() throws Exception {
        var vault = new TinkCredentialVault(new CredentialProperties(dir.resolve("keyset.json"), true));
        var sealed = vault.seal(UUID.randomUUID(), new ConnectionSecret.Password("s3cret-pw"));

        assertThatThrownBy(() -> vault.open(UUID.randomUUID(), sealed)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void reusesAnExistingKeysetAcrossRestarts() throws Exception {
        Path keyset = dir.resolve("keyset.json");
        UUID id = UUID.randomUUID();
        var sealed = new TinkCredentialVault(new CredentialProperties(keyset, true))
                .seal(id, new ConnectionSecret.Password("pw"));

        var restarted = new TinkCredentialVault(new CredentialProperties(keyset, false));

        assertThat(restarted.open(id, sealed)).isEqualTo(new ConnectionSecret.Password("pw"));
        assertThat(Files.readString(keyset)).contains("primaryKeyId");
    }

    @Test
    void refusesToStartWithoutAKeysetUnlessAllowedToCreateOne() {
        assertThatThrownBy(() -> new TinkCredentialVault(new CredentialProperties(dir.resolve("missing.json"), false)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Credential keyset not found");
    }
}
