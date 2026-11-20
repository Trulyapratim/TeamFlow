# TeamFlow — M1 Backend Setup Guide

**Guide version:** 0.2  
**Toolchain decision date:** 2026-11-01

## 1. Confirmed setup choices

- Project: Maven
- Language: Java
- Spring Boot: 4.1.2 (stable release listed in the official documentation on 2026-11-01)
- Group: `com.teamflow`
- Artifact: `teamflow-backend`
- Name: `teamflow-backend`
- Package name: `com.teamflow`
- Packaging: Jar
- Java: 21
- Initial dependency: Spring Web (Boot 4 MVC starter: `spring-boot-starter-webmvc`)

Use Spring Initializr: https://start.spring.io/

For the first checkpoint, do not add JPA, PostgreSQL, Spring Security, Lombok, or frontend dependencies. We will add dependencies when we understand why each one is needed. Keep the generated Maven Wrapper files.

## 2. Local environment check (macOS)

After unzipping the generated project and opening its root folder in IntelliJ, run these commands in the IntelliJ terminal (or macOS Terminal):

```bash
java -version
./mvnw -v
./mvnw test
```

Expected: Java 21 is selected; Maven Wrapper downloads/uses its configured Maven distribution; the initial project test/build completes successfully. Record the actual output in `BUILD_TRACKER.md`. Do not claim success until the commands have run on the project owner's machine.

## 3. First application run

Once the build/test command succeeds:

```bash
./mvnw spring-boot:run
```

Wait for a `Started ...` message. The first run may take longer while Maven downloads dependencies. Stop the server with `Ctrl+C`.

## 4. What we will learn in this checkpoint

- `pom.xml`: Maven project descriptor, dependencies, plugins, and parent-based dependency management.
- Maven Wrapper: project-local Maven launcher; it avoids relying on a globally installed Maven.
- `@SpringBootApplication`: combines Spring Boot configuration, auto-configuration, and component scanning.
- `SpringApplication.run(...)`: bootstraps the Spring application context and embedded web server.
- `@RestController` and `@GetMapping`: expose an HTTP endpoint.
- `@Service` and constructor injection: demonstrate a Spring-managed bean and dependency injection.

We will add the health endpoint only after the generated skeleton builds and starts. This keeps setup errors separate from our own code errors.

## 5. Verified local checkpoint (2026-11-01)

The project owner reported the following results:

- `java -version`: OpenJDK 27 (Homebrew).
- `./mvnw -v`: Maven 3.10.0, running on Java 27.
- Maven compiler log: `javac [debug parameters release 21]`.
- `./mvnw test`: 1 test run, 0 failures, 0 errors; `BUILD SUCCESS`.
- `./mvnw spring-boot:run`: application started successfully on port 8080 after stopping the separately installed Homebrew Tomcat service.
- `GET /api/health`: user confirmed response `{"status":"UP","message":"TeamFlow is running!"}`.

**Important environment distinction:** The project's compiler target is 21, but the active local runtime reported by Java and Maven is 27. Decide whether to install/select JDK 21 locally or formally accept Java 27 as the development runtime while retaining Java 21 bytecode compatibility. Do not describe Java 21 as the active local runtime until verified.

## 6. Official references

- System requirements: https://docs.spring.io/spring-boot/system-requirements.html
- First Spring Boot application: https://docs.spring.io/spring-boot/tutorial/first-application/
- Spring Initializr: https://start.spring.io/
