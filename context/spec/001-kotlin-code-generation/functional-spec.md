# Functional Specification: Generate Kotlin jOOQ Classes

- **Roadmap Item:** Generate Kotlin jOOQ Classes - Add support for generating Kotlin-specific jOOQ classes using `KotlinGenerator`, enabling type-safe database access for Kotlin projects with idiomatic Kotlin syntax.
- **Status:** Draft
- **Author:** Poe

---

## 1. Overview and Rationale (The "Why")

### Problem Statement
Kotlin backend developers using the current plugin receive Java-generated jOOQ classes, which are usable in Kotlin but lack idiomatic Kotlin features. This results in:
- Missing Kotlin-specific language features (nullable types, data classes, default parameters, companion objects)
- Less readable and less type-safe code in Kotlin projects
- Developers having to work around Java conventions in their Kotlin codebases

### Desired Outcome
Enable Kotlin projects to automatically generate Kotlin-native jOOQ classes that leverage the full power of Kotlin's type system and language features, making database access code feel natural and idiomatic in Kotlin projects.

### Success Measurement
- Kotlin projects generate `.kt` files instead of `.java` files
- Generated code includes Kotlin-specific features (nullable types, data classes, etc.)
- Auto-detection works seamlessly without requiring manual configuration in 90%+ of cases
- Zero breaking changes for existing Java projects

---

## 2. Functional Requirements (The "What")

### Requirement 1: Automatic Generator Detection

**As a** developer using the plugin in a Kotlin project, **I want** the plugin to automatically detect my project type and use the appropriate code generator, **so that** I don't have to manually configure the generator.

**Acceptance Criteria:**
- [ ] **Given** a Gradle project has the `kotlin` plugin applied (and not the `java` plugin), **when** the `jooqGenerate` task runs, **then** the plugin uses `org.jooq.codegen.KotlinGenerator` automatically.
- [ ] **Given** a Gradle project has only the `java` plugin applied (and not the `kotlin` plugin), **when** the `jooqGenerate` task runs, **then** the plugin uses `org.jooq.codegen.JavaGenerator` automatically.
- [ ] **Given** a Gradle project has both `kotlin` and `java` plugins applied, **when** the `jooqGenerate` task runs, **then** the plugin uses `org.jooq.codegen.KotlinGenerator` (Kotlin takes precedence).

### Requirement 2: Manual Generator Override

**As a** developer, **I want** to be able to explicitly specify which code generator to use, **so that** I can override the auto-detection behavior when needed.

**Acceptance Criteria:**
- [ ] **Given** I configure `generatorName = "org.jooq.codegen.JavaGenerator"` in my `jooqGenerator {}` block, **when** the `jooqGenerate` task runs, **then** the plugin uses `JavaGenerator` regardless of which plugins are applied to my project.
- [ ] **Given** I configure `generatorName = "org.jooq.codegen.KotlinGenerator"` in my `jooqGenerator {}` block, **when** the `jooqGenerate` task runs, **then** the plugin uses `KotlinGenerator` regardless of which plugins are applied to my project.

### Requirement 3: Kotlin-Specific Code Generation

**As a** Kotlin developer, **I want** the generated jOOQ classes to use idiomatic Kotlin syntax and features, **so that** the code integrates naturally with my Kotlin codebase.

**Acceptance Criteria:**
- [ ] **Given** the plugin uses `KotlinGenerator`, **when** code generation completes, **then** all generated files have a `.kt` extension (not `.java`).
- [ ] **Given** the plugin uses `KotlinGenerator`, **when** code generation completes, **then** the generated code includes Kotlin nullable types (e.g., `String?` for nullable database columns, `String` for non-nullable columns).
- [ ] **Given** the plugin uses `KotlinGenerator`, **when** code generation completes, **then** the generated code uses Kotlin data classes where applicable.
- [ ] **Given** the plugin uses `KotlinGenerator`, **when** code generation completes, **then** the generated code leverages other Kotlin language features (default parameters, companion objects, etc.) as provided by jOOQ's KotlinGenerator.

### Requirement 4: Consistent Output Configuration

**As a** developer, **I want** Kotlin-generated files to use the same output directory configuration as Java files, **so that** I have a consistent project structure.

**Acceptance Criteria:**
- [ ] **Given** I have configured `outputDir = "generated/jooq"`, **when** the plugin generates Kotlin code, **then** the `.kt` files are placed in the same `generated/jooq` directory (not a separate Kotlin-specific directory).
- [ ] **Given** I have configured `packageName = "com.example.db"`, **when** the plugin generates Kotlin code, **then** the generated `.kt` files use the `com.example.db` package (same as Java).

### Requirement 5: Graceful Fallback on Errors

**As a** developer, **I want** the plugin to handle generator errors gracefully, **so that** my build doesn't fail unexpectedly.

**Acceptance Criteria:**
- [ ] **Given** the plugin auto-detects or is configured to use `KotlinGenerator`, **when** the KotlinGenerator class is not available in the classpath or fails to initialize, **then** the plugin logs a warning message and automatically falls back to `JavaGenerator`.
- [ ] **Given** the plugin auto-detects or is configured to use `KotlinGenerator`, **when** KotlinGenerator fails during code generation, **then** the plugin logs the error and automatically falls back to `JavaGenerator` to complete the build.
- [ ] **Given** the plugin falls back to `JavaGenerator`, **when** the build completes, **then** the build log clearly indicates that fallback occurred and why (e.g., "KotlinGenerator not available, falling back to JavaGenerator").

---

## 3. Scope and Boundaries

### In-Scope

- Auto-detection of project type (Kotlin vs Java) based on applied Gradle plugins
- Support for `org.jooq.codegen.KotlinGenerator` for Kotlin projects
- Support for `org.jooq.codegen.JavaGenerator` for Java projects (existing functionality)
- Manual override of generator via `generatorName` configuration property
- Generation of `.kt` files with Kotlin-specific language features
- Graceful fallback to JavaGenerator on errors
- Consistent output directory configuration for both Java and Kotlin

### Out-of-Scope

- **GitHub Migration & Publishing** (separate roadmap item - Phase 3)
- **Migrate Repository to GitHub** (separate roadmap item - Phase 3)
- **Configure GitHub Packages** (separate roadmap item - Phase 3)
- Support for custom jOOQ generators beyond Java and Kotlin
- Mixed Java + Kotlin generation in a single build (only one generator runs per build)
- Configuration of jOOQ generator internals beyond the generator class name
- Performance optimization for large schemas
- Support for databases other than PostgreSQL
