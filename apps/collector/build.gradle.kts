plugins {
    id("org.springframework.boot")
}

// Separate deployable from the API so it can later run inside a customer's network (self-hosted collector).
dependencies {
    implementation(project(":libs:core"))
    implementation(project(":libs:adapter-postgres"))
    implementation(project(":libs:adapter-mongodb"))

    implementation("org.springframework.boot:spring-boot-starter-webmvc") // health probes only
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
}
