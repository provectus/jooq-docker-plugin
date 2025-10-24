plugins {
    `java-gradle-plugin`
    kotlin("jvm") version "2.0.21"
    `maven-publish`
    id("org.gradle.kotlin.kotlin-dsl") version "5.2.0"
}

group = "com.provectus.plugin"
val artifact = "jooqDockerGenerator"
version = "1.0.1"

repositories {
    mavenLocal()
    mavenCentral()
}

tasks {
    compileKotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(platform("org.jetbrains.kotlin:kotlin-bom"))
    implementation("org.jetbrains.kotlin:kotlin-stdlib")
    implementation(gradleApi())
    implementation(platform("org.testcontainers:testcontainers-bom:1.17.3"))
    implementation("org.testcontainers:testcontainers")
    implementation("org.testcontainers:postgresql")
    implementation("org.postgresql:postgresql:42.3.6")
    implementation("org.flywaydb:flyway-core:9.0.4")
    implementation("org.slf4j:slf4j-api:1.7.36")
    implementation("org.slf4j:jul-to-slf4j:1.7.36")
    implementation("ch.qos.logback:logback-classic:1.2.11")
    implementation("ch.qos.logback:logback-core:1.2.11")
    implementation("org.jooq:jooq-codegen:3.17.2")
    implementation("net.java.dev.jna:jna:5.12.1")
    implementation("net.java.dev.jna:jna-platform:5.12.1")
}

gradlePlugin {
    plugins {
        register("plugin") {
            id = "$group.$artifact"
            implementationClass = "com.provectus.plugin.generator.JooqDockerGeneratorPlugin"
        }
    }
}

publishing {
    repositories {
        mavenLocal()
        maven {
            name = "GitLabPackages"
            url = uri("https://gitlab.provectus.com/api/v4/projects/1234/packages/maven")
            credentials {
                username = project.findProperty("gitlab.user") as String? ?: System.getenv("GITLAB_USERNAME")
                password = project.findProperty("gitlab.token") as String? ?: System.getenv("GITLAB_TOKEN")
            }
        }
    }
}
