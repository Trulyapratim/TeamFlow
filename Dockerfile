
# Stage 1: Build the Spring Boot application
FROM maven:3.9.13-eclipse-temurin-21 AS build

WORKDIR /workspace

COPY pom.xml .
COPY src ./src

RUN mvn -B -DskipTests package


# Stage 2: Run Spring Boot with Java 21
FROM eclipse-temurin:21-jre

WORKDIR /app

# Create a dedicated non-root user and group
RUN groupadd --gid 10001 teamflow \
    && useradd --uid 10001 --gid 10001 \
       --no-create-home --shell /usr/sbin/nologin teamflow

# Copy the executable JAR and assign ownership
COPY --from=build --chown=10001:10001 \
    /workspace/target/*.jar app.jar

# HTTP client for container health checks
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

USER teamflow

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]