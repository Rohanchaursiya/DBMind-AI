package ai.dbmind.api.connection.infrastructure;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param keysetPath      Tink AEAD keyset (JSON) used to encrypt connection secrets
 * @param createIfMissing generate a keyset on first start; development only, since losing the
 *                        file makes every stored secret unreadable
 */
@ConfigurationProperties("dbmind.credentials")
record CredentialProperties(Path keysetPath, boolean createIfMissing) {}
