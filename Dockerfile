# One Dockerfile for every service: docker build --build-arg MODULE=knowledge/knowledge-api .
# Tests run in CI (they need Docker for Testcontainers), so the image build skips them.
FROM eclipse-temurin:21-jdk AS build
ARG MODULE
WORKDIR /app
COPY . .
# The wrapper downloads Maven without retrying.
RUN --mount=type=cache,target=/root/.m2 for i in 1 2 3; do ./mvnw -q -v > /dev/null && break; sleep 10; done; \
    ./mvnw -q -B -ntp package -DskipTests -pl "$MODULE" -am \
    && java -Djarmode=tools -jar "$MODULE"/target/*.jar extract --layers --launcher --destination /extracted

# Only attached by the environments that set JAVA_TOOL_OPTIONS=-javaagent (Datadog).
FROM eclipse-temurin:21-jdk AS agent
ARG DD_JAVA_AGENT=1.70.0
ARG DD_JAVA_AGENT_SHA256=b9d5b62b74fc9cbbd9234fb9a1d1d6d7dade209349794d267d74d865a0774bb3
RUN curl -fsSL --retry 5 --retry-all-errors -o /dd-java-agent.jar \
      "https://github.com/DataDog/dd-trace-java/releases/download/v$DD_JAVA_AGENT/dd-java-agent-$DD_JAVA_AGENT.jar" \
    && echo "$DD_JAVA_AGENT_SHA256  /dd-java-agent.jar" | sha256sum -c -

FROM eclipse-temurin:21-jre
RUN groupadd --system casebase && useradd --system --gid casebase --home /app casebase \
    && mkdir -p /data && chown casebase:casebase /data
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
COPY --from=agent /dd-java-agent.jar /opt/dd-java-agent.jar
USER casebase
ENV SERVER_ADDRESS=0.0.0.0 \
    CASEBASE_STORAGE_PATH=/data \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
