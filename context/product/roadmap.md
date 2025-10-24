# Product Roadmap: jooq-docker-plugin

_This roadmap outlines our strategic direction based on customer needs and business goals. It focuses on the "what" and "why," not the technical "how."_

---

### Phase 1: Core Plugin Foundation ✅ COMPLETED

_The foundational features that form the core of the plugin._

- [x] **Gradle Plugin Structure**
  - [x] **Plugin Registration & Initialization:** Create the base Gradle plugin that can be applied to projects using the standard `plugins {}` block, ensuring seamless integration with the Gradle build system.
  - [x] **Configuration DSL:** Provide a simple, intuitive DSL (`jooqGenerator {}`) that allows developers to configure the plugin with sensible defaults requiring minimal setup.

- [x] **Docker Database Management**
  - [x] **Automated PostgreSQL Container Lifecycle:** Automatically spin up a PostgreSQL Docker container at build time, manage its lifecycle, and tear it down when code generation is complete, eliminating manual database setup.

---

### Phase 2: Migration & Code Generation ✅ COMPLETED

_Core value delivery: applying schema changes and generating code._

- [x] **Flyway Migration Integration**
  - [x] **Automatic Migration Execution:** Detect and execute all Flyway migration scripts from a configurable directory (default: `src/main/resources/db/migration`) against the Docker database, ensuring schema consistency.

- [x] **jOOQ Java Code Generation**
  - [x] **Java Code Generation:** Generate type-safe jOOQ database classes for Java projects.
  - [x] **Configurable Output & Exclusions:** Allow developers to specify output directories, package names, schema names, and table exclusions (e.g., `flyway_schema_history`) to match their project structure.

---

### Phase 3: Kotlin Support & Distribution

_Simple enhancements to support Kotlin projects and make the plugin publicly available._

- [ ] **Kotlin Code Generation**
  - [ ] **Generate Kotlin jOOQ Classes:** Add support for generating Kotlin-specific jOOQ classes using `KotlinGenerator`, enabling type-safe database access for Kotlin projects with idiomatic Kotlin syntax.

- [ ] **GitHub Migration & Publishing**
  - [ ] **Migrate Repository to GitHub:** Move the project from GitLab to GitHub, making it more discoverable and accessible to the open-source community.
  - [ ] **Configure GitHub Packages:** Set up Maven publishing to GitHub Packages, allowing developers to easily add the plugin to their projects using standard Gradle dependency resolution without manual downloads.
