# syntax=docker/dockerfile:1.7
# The jar is platform-independent: build it once on the build machine's own architecture.
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar -x test \
 && java -Djarmode=tools -jar build/libs/hirelane.jar extract --destination /out

FROM eclipse-temurin:21-jre
RUN groupadd --system --gid 10001 hirelane \
 && useradd --system --uid 10001 --gid hirelane --home-dir /app hirelane \
 && mkdir -p /data/uploads && chown -R hirelane:hirelane /data
WORKDIR /app
COPY --from=build --chown=hirelane:hirelane /out/ ./
USER hirelane
ENV HIRELANE_STORAGE_PATH=/data/uploads \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
VOLUME /data/uploads
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "hirelane.jar"]
