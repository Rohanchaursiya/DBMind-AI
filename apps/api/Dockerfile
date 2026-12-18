# syntax=docker/dockerfile:1
# Build context: repository root.
FROM gradle:9.9.4-jdk21 AS build
WORKDIR /src
COPY . .
# The image ships the same Gradle version as the wrapper, so no download is needed;
# the cache mount keeps dependencies between builds.
RUN --mount=type=cache,target=/home/gradle/.gradle,sharing=locked \
    gradle :apps:api:bootJar --no-daemon -q

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 dbmind \
    && mkdir -p /var/lib/dbmind && chown dbmind /var/lib/dbmind
# Holds the credential keyset in development (a named volume inherits this ownership).
VOLUME /var/lib/dbmind
COPY --from=build /src/apps/api/build/libs/*.jar app.jar
USER dbmind
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
