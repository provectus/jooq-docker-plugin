# System Architecture Overview: jooq-docker-plugin

---

## 1. Plugin Technology Stack

- **Gradle Plugin Framework:** Gradle Plugin API with Kotlin DSL
- **Primary Language:** Kotlin 2.0.21 (JVM Target 21)
- **Container Management:** Testcontainers 1.17.3 (PostgreSQL module)
- **Database Migration:** Flyway Core 9.0.4
- **Code Generation:** jOOQ Codegen 3.17.2 with dual generator support:
  - `org.jooq.codegen.JavaGenerator` for Java projects
  - `org.jooq.codegen.KotlinGenerator` for Kotlin projects
- **Database Driver:** PostgreSQL JDBC 42.3.6
- **Logging:** SLF4J 1.7.36 with Logback 1.2.11

---

## 2. Build & Dependency Management

- **Gradle Version:** 8.14.3 (Kotlin DSL)
- **Java Toolchain:** JDK 21
- **Multi-module Structure:** Root project + `plugin` submodule
- **Dependency Repository:** Maven Central (for dependency resolution)
- **Platform BOMs:** Kotlin BOM, Testcontainers BOM (for version management)

---

## 3. Runtime Environment & Requirements

### Developer/User Requirements

- **JDK:** Java 21 or higher (required for running the plugin)
- **Docker:** Docker Engine (required for spinning up PostgreSQL containers)
- **Gradle:** 7.0+ (compatible with Gradle 8.x)

### Ephemeral Runtime Components (Managed by Plugin)

- **PostgreSQL Container:** Temporary Docker container (postgres:15-alpine by default)
  - Automatically started during build
  - Automatically stopped and removed after code generation
  - No persistent data storage
- **Flyway Migration Runner:** In-memory execution during build
- **jOOQ Code Generator:** In-memory execution during build

---

## 4. Distribution & Publishing

### Package Distribution

- **Primary Distribution Channel:** GitHub Packages (Maven repository)
- **Publishing Protocol:** Maven Publish plugin with GitHub Packages authentication

### Repository Structure

- **Source Repository:** GitHub (migrated from GitLab)
- **Package Registry:** GitHub Packages at `maven.pkg.github.com/OWNER/REPOSITORY`

### Version Management

- **Versioning Scheme:** Semantic Versioning (MAJOR.MINOR.PATCH)
- **Current Version:** 1.0.0

---

## 5. Configuration & Extensibility

### Plugin Configuration DSL

- **Extension Name:** `jooqGenerator`
- **Configuration Model:** Gradle Extension API with typed properties
- **Default Configuration Strategy:** Convention over configuration (sensible defaults, minimal required config)

### Configurable Components

**Code Generation:**
- `generatorName`: Generator class (JavaGenerator or KotlinGenerator)
- `packageName`: Target package for generated code
- `outputDir`: Output directory (default: `generated/jooq`)

**Database Schema:**
- `inputSchema`: Schema name (default: `public`)
- `excludes`: Tables to exclude (default: `flyway_schema_history`)

**Migration:**
- `migrationDir`: Flyway migration directory (default: `src/main/resources/db/migration`)

**Container:**
- `imageName`: PostgreSQL Docker image (default: `postgres:15-alpine`)
- `proxy`: Docker registry proxy (default: empty)

### Build Integration

- **Task Name:** `jooqGenerate`
- **Automatic Dependency:** Runs before `compileKotlin` and `compileJava`
- **Output Registration:** Generated code automatically registered as Gradle task output

---

## 6. Observability & Error Handling

### Logging

- **Framework:** SLF4J with Logback backend
- **Log Levels:** INFO for progress updates, DEBUG for detailed execution, ERROR for failures
- **Bridge:** JUL-to-SLF4J for capturing Docker/Testcontainers logs

### Error Handling

- **Migration Failures:** Clear error messages with SQL file location and failure reason
- **Docker Issues:** Helpful messages if Docker daemon is not running or image cannot be pulled
- **Configuration Errors:** Validation errors displayed before task execution
