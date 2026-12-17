package ai.dbmind.api.shared.id;

import java.util.UUID;

/** Creates identifiers for new aggregates. Injected so tests can use predictable ids. */
@FunctionalInterface
public interface IdGenerator {

    UUID newId();
}
