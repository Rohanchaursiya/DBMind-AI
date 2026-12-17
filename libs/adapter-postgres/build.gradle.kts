dependencies {
    "api"(project(":libs:adapter-spi"))
    "implementation"("org.postgresql:postgresql")
    "implementation"("org.slf4j:slf4j-api")

    "testImplementation"("org.testcontainers:testcontainers-postgresql")
    "testImplementation"("org.testcontainers:testcontainers-junit-jupiter")
    "testRuntimeOnly"("org.slf4j:slf4j-simple")
}
