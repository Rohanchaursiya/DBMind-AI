plugins {
    id("org.springframework.boot")
    id("org.openapi.generator")
}

val contractFile = rootProject.layout.projectDirectory.file("contracts/openapi/openapi.yaml")
val generatedDir = layout.buildDirectory.dir("generated/openapi")

dependencies {
    implementation(platform(libs.spring.modulith.bom))
    testImplementation(platform(libs.spring.modulith.bom))

    implementation(project(":libs:core"))
    implementation(project(":libs:adapter-postgres"))
    implementation(project(":libs:adapter-mongodb"))

    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-security")
    // Validates the JWT access token on every request.
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    // Login attempt counters shared by all API instances.
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-mail")
    implementation("org.springframework.modulith:spring-modulith-starter-core")
    // Persists domain events until their listeners succeed (transactional outbox).
    implementation("org.springframework.modulith:spring-modulith-starter-jdbc")
    // Argon2 password hashing (Spring Security delegates to Bouncy Castle).
    runtimeOnly(libs.bouncycastle)
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.springframework.modulith:spring-modulith-starter-test")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.awaitility:awaitility")
}

springBoot {
    buildInfo() // exposes the version through BuildProperties
}

// Contract first: controllers implement interfaces generated from contracts/openapi/openapi.yaml,
// so the implementation cannot drift from the published API.
openApiGenerate {
    generatorName = "spring"
    inputSpec = contractFile
    outputDir = generatedDir
    apiPackage = "ai.dbmind.contract.api"
    modelPackage = "ai.dbmind.contract.model"
    configOptions = mapOf(
        "interfaceOnly" to "true",
        "skipDefaultInterface" to "true",
        "useSpringBoot4" to "true",
        "useRecords" to "true",
        "useJspecify" to "true",
        "generateJsonIncludeAnnotations" to "false",
        "generateJsonSetterNullsAnnotations" to "false",
        "useJakartaEe" to "true",
        "useTags" to "true",
        "useBeanValidation" to "true",
        "openApiNullable" to "false",
        "documentationProvider" to "none",
        "annotationLibrary" to "none",
        "hideGenerationTimestamp" to "true",
        "sourceFolder" to "src/main/java",
    )
    globalProperties = mapOf("apis" to "", "models" to "", "supportingFiles" to "false")
}

sourceSets.main {
    java.srcDir(generatedDir.map { it.dir("src/main/java") })
}

tasks.compileJava {
    dependsOn(tasks.openApiGenerate)
}

// Serve the contract itself as the API description: one source of truth, no annotation-generated drift.
tasks.processResources {
    from(contractFile) { into("static/api") }
}
