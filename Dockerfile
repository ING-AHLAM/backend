# syntax=docker/dockerfile:1.7

# ---- Dependencies: resolve Maven dependencies separately for better caching ----
FROM maven:3.9.9-eclipse-temurin-21 AS deps
WORKDIR /workspace
COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline

# ---- Build: compile and package the Spring Boot executable JAR ----
FROM deps AS build
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -DskipTests package

# ---- Test: executed explicitly by the Jenkins "Test" stage ----
FROM build AS test
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp test

# ---- Runtime: small JRE image running as a non-root user ----
FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S app && adduser -S -G app app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/target/app.jar /app/app.jar
USER app
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
