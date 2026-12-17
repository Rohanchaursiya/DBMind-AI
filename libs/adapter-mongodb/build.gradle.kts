dependencies {
    "api"(project(":libs:adapter-spi"))
    "implementation"("org.mongodb:mongodb-driver-sync")

    "testImplementation"("org.testcontainers:testcontainers-mongodb")
    "testImplementation"("org.testcontainers:testcontainers-junit-jupiter")
    "testRuntimeOnly"("org.slf4j:slf4j-simple")
}
