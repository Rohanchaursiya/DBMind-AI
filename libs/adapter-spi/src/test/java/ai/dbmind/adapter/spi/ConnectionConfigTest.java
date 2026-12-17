package ai.dbmind.adapter.spi;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ConnectionConfigTest {

    @Test
    void toStringNeverContainsPasswordOrUri() {
        var config = new ConnectionConfig(DatabaseType.POSTGRESQL, "db.local", 5432, "app", "reader",
                "s3cret".toCharArray(), true, "postgresql://reader:s3cret@db.local/app");

        assertThat(config.toString()).doesNotContain("s3cret").contains("db.local");
    }
}
