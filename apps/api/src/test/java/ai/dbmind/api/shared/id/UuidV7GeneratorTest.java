package ai.dbmind.api.shared.id;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class UuidV7GeneratorTest {

    @Test
    void producesVersion7WithIetfVariant() {
        UUID id = new UuidV7Generator(Clock.systemUTC()).newId();

        assertThat(id.version()).isEqualTo(7);
        assertThat(id.variant()).isEqualTo(2);
    }

    @Test
    void embedsTheClockTimestamp() {
        Instant now = Instant.parse("2026-12-17T10:15:30.123Z");
        UUID id = new UuidV7Generator(Clock.fixed(now, ZoneOffset.UTC)).newId();

        assertThat(id.getMostSignificantBits() >>> 16).isEqualTo(now.toEpochMilli());
    }

    @Test
    void idsFromLaterMillisecondsSortAfterEarlierOnes() {
        var earlier = new UuidV7Generator(Clock.fixed(Instant.ofEpochMilli(1_000), ZoneOffset.UTC)).newId();
        var later = new UuidV7Generator(Clock.fixed(Instant.ofEpochMilli(1_001), ZoneOffset.UTC)).newId();

        // Compare as unsigned strings: that is how Postgres orders uuid values.
        assertThat(later.toString()).isGreaterThan(earlier.toString());
    }

    @Test
    void idsAreUnique() {
        var generator = new UuidV7Generator(Clock.systemUTC());

        assertThat(IntStream.range(0, 10_000).mapToObj(i -> generator.newId())).doesNotHaveDuplicates();
    }
}
