# Product Definition: jooq-docker-plugin

## Vision

To eliminate the manual overhead of setting up databases and running migrations for jOOQ code generation, enabling developers to focus on building features instead of managing infrastructure.

## Target Audience

- Java/Kotlin backend developers using jOOQ for database access
- Teams using Flyway for database migrations
- Projects that want type-safe database code without manual setup

## Core Features

1. Docker-based PostgreSQL database setup (automatic container management)
2. Flyway migration execution (applies schema changes automatically)
3. jOOQ code generation (creates type-safe database classes)
4. Gradle build lifecycle integration (runs as part of the build)
5. Configurable schema, exclusions, and output settings
