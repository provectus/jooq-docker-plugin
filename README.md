# Getting Started

## lh-jooq-docker-plugin
### !!!The plugin isn't added to any artifactory yet!!!

It is a gradle plugin that (during build time) creates docker container of PostgreSQL database, applies migrations (from `src/main/resources/db/migration` by default) and generated jOOQ files based on resulting schema

## How to use
1. add provectus artifactory to `settigns.gradle.kts` 
2. add plugin to project `plugins` definitions:
 ```kotlin
plugins {
    id("com.provectus.plugin.jooqDockerGenerator") version "<version>"
}
```
3. (OPTIONAL) configure plugin:
```kotlin
jooqDockerGenerator {
    // all of these are default values
    generatorName = GeneratorName.JAVA
    inputSchema = "public"
    excludes = "flyway_schema_history"
    proxy = ""
    imageName = "postgres:15-alpine"
    packageName = "com.provectus.generated.jooq"
    migrationsDir = "src/main/resources/db/migration"
    outputDir = "generated/jooq"
    // see configuration details for Generator at https://www.jooq.org/doc/latest/manual/code-generation/codegen-advanced/
    generator = Generator()
}
```
4. add generated dir to kotlin and/or java sourceSets:
```kotlin
kotlin {
    sourceSets {
        val main by getting {
            val jooqDockerGenerate by tasks.getting(JooqDockerGeneratorTask::class)
            kotlin.srcDirs(
                jooqDockerGenerate.outputs,
            )
        }
    }
}

java {
    sourceSets {
        val main by getting {
            val jooqDockerGenerate by tasks.getting(JooqDockerGeneratorTask::class)
            java.srcDirs(
                jooqDockerGenerate.outputs,
            )
        }
    }
}
```
