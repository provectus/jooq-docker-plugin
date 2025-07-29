# hops-jooq-docker-plugin

A Gradle plugin that creates a Docker container of PostgreSQL database during build time, applies migrations (from `src/main/resources/db/migration` by default) and generates jOOQ files based on the resulting schema.

## How to use

1. Add the plugin to your project's `plugins` block:
```kotlin
plugins {
    id("com.provectus.plugin.jooqDockerGenerator") version "<version>"
}
```

2. (Optional) Configure the plugin:
```kotlin
jooqGenerator {
    // All of these are default values
    generatorName = "org.jooq.codegen.KotlinGenerator"
    inputSchema = "hopsplatform"
    excludes = "flyway_schema_history"
    proxy = ""
    imageName = "postgres:15-alpine"
    packageName = ""
    migrationDir = "src/main/resources/db/migration"
    outputDir = "generated/jooq"
}
```

3. Add the generated directory to your Kotlin and/or Java source sets:
```kotlin
kotlin {
    sourceSets {
        val main by getting {
            val jooqGenerate by tasks.getting(JooqGeneratorTask::class)
            kotlin.srcDirs(
                jooqGenerate.outputs,
            )
        }
    }
}

java {
    sourceSets {
        val main by getting {
            val jooqGenerate by tasks.getting(JooqGeneratorTask::class)
            java.srcDirs(
                jooqGenerate.outputs,
            )
        }
    }
}
```

## Features

- Docker-based PostgreSQL database setup
- Flyway migration support
- jOOQ code generation
- Kotlin and Java compatibility
- Configurable database schema and exclusions
- Integration with Gradle build lifecycle
