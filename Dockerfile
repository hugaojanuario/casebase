# One Dockerfile for every service: docker build --build-arg MODULE=knowledge/knowledge-api .
# Tests run in CI (they need Docker for Testcontainers), so the image build skips them.
FROM eclipse-temurin:21-jdk AS build
ARG MODULE
WORKDIR /app
COPY . .
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B -ntp package -DskipTests -pl "$MODULE" -am \
    && java -Djarmode=tools -jar "$MODULE"/target/*.jar extract --layers --launcher --destination /extracted

FROM eclipse-temurin:21-jre
RUN groupadd --system casebase && useradd --system --gid casebase --home /app casebase \
    && mkdir -p /data && chown casebase:casebase /data
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
USER casebase
ENV SERVER_ADDRESS=0.0.0.0 \
    CASEBASE_STORAGE_PATH=/data \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
