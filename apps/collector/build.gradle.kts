plugins {
    id("org.springframework.boot")
}

// Separate deployable from the API so it can later run inside a customer's network (self-hosted collector).
// It shares the app database with the API: the API owns the schema (Flyway); the collector only takes
// queued runs and writes discovery results.
dependencies {
    implementation(project(":libs:core"))
    implementation(project(":libs:adapter-postgres"))
    implementation(project(":libs:adapter-mongodb"))

    implementation("org.springframework.boot:spring-boot-starter-webmvc") // health probes only
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-mongodb")
    testImplementation("org.mongodb:mongodb-driver-sync") // to seed test data
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    // Tests create the app database with the API's own migrations.
    testImplementation("org.flywaydb:flyway-core")
    testRuntimeOnly("org.flywaydb:flyway-database-postgresql")
}
