package ai.dbmind.api.shared.id;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/**
 * RFC 9562 version 7 UUIDs: a 48-bit millisecond timestamp followed by random bits.
 *
 * <p>Ids sort by creation time, which keeps B-tree indexes compact (unlike random v4 ids) and lets
 * the last id of a page serve directly as a keyset pagination cursor.
 */
public final class UuidV7Generator implements IdGenerator {

    private final Clock clock;
    private final SecureRandom random;

    public UuidV7Generator(Clock clock) {
        this(clock, new SecureRandom());
    }

    UuidV7Generator(Clock clock, SecureRandom random) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public UUID newId() {
        long timestamp = clock.millis() & 0xFFFF_FFFF_FFFFL;
        long randA = random.nextInt(1 << 12);
        long randB = random.nextLong() & 0x3FFF_FFFF_FFFF_FFFFL;

        long mostSignificant = (timestamp << 16) | (0x7L << 12) | randA; // version 7
        long leastSignificant = (0x2L << 62) | randB; // IETF variant
        return new UUID(mostSignificant, leastSignificant);
    }
}
