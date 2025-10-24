package com.provectus.plugin.generator

import org.flywaydb.core.Flyway
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import org.jooq.codegen.GenerationTool
import org.jooq.meta.jaxb.*
import org.jooq.meta.jaxb.Target
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

class JooqDockerGeneratorPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.extensions.create<JooqGeneratorExtension>("jooqGenerator")
        val generateTask = project.tasks.register<JooqGeneratorTask>("jooqGenerate")
        project.afterEvaluate {
            project.tasks.findByName("compileKotlin")?.dependsOn(generateTask)
            project.tasks.findByName("compileJava")?.dependsOn(generateTask)
        }
    }

    companion object {
        fun determineGenerator(project: Project, configuredGenerator: String?): String {
            // If explicitly configured, use that (manual override)
            if (configuredGenerator != null) {
                return configuredGenerator
            }

            // Auto-detection logic
            val hasKotlinPlugin = project.pluginManager.hasPlugin("org.jetbrains.kotlin.jvm") ||
                                 project.pluginManager.hasPlugin("org.jetbrains.kotlin.android") ||
                                 project.pluginManager.hasPlugin("org.jetbrains.kotlin.multiplatform")

            val hasJavaPlugin = project.pluginManager.hasPlugin("java") ||
                               project.pluginManager.hasPlugin("java-library")

            return when {
                hasKotlinPlugin -> "org.jooq.codegen.KotlinGenerator"
                hasJavaPlugin -> "org.jooq.codegen.JavaGenerator"
                else -> "org.jooq.codegen.JavaGenerator" // Safe default
            }
        }
    }
}

open class JooqGeneratorTask : DefaultTask() {
    private val extension = project.extensions.getByType<JooqGeneratorExtension>()

    @InputFiles
    val inputDirectory = project.objects.fileCollection().from(extension.migrationDir)

    @OutputDirectory
    val outputDirectory = project.objects.directoryProperty()
        .convention(project.layout.buildDirectory.dir(extension.outputDir))

    @TaskAction
    fun execute() {
        KPostgreSQLContainer("${extension.proxy}${extension.imageName}").use {
            it.start()
            migrate(it)
            codeGenerate(it)
            it.stop()
        }
    }

    private fun migrate(container: KPostgreSQLContainer) {
        val flyway = Flyway.configure()
            .dataSource(container.jdbcUrl, container.username, container.password)
            .defaultSchema(extension.inputSchema)
            .locations("filesystem:${inputDirectory.files.first().absolutePath}")
            .load()
        flyway.migrate()
    }

    private fun codeGenerate(container: KPostgreSQLContainer) {
        val detectedGenerator = JooqDockerGeneratorPlugin.determineGenerator(project, extension.generatorName)
        val generatorToUse = validateGeneratorWithFallback(detectedGenerator)
        logger.info("Using jOOQ generator: $generatorToUse")
        logger.info("Started code generation to ${outputDirectory.asFile.get().absolutePath}")

        executeCodeGeneration(generatorToUse, container)
    }

    private fun executeCodeGeneration(generatorName: String, container: KPostgreSQLContainer) {
        val jooqConf: Configuration = Configuration()
            .withJdbc(
                Jdbc()
                    .withDriver("org.postgresql.Driver")
                    .withUrl(container.jdbcUrl)
                    .withUser(container.username)
                    .withPassword(container.password)
            )
            .withGenerator(
                Generator()
                    .withStrategy(Strategy().withName("org.jooq.codegen.DefaultGeneratorStrategy"))
                    .withName(generatorName)
                    .withDatabase(
                        Database()
                            .withName("org.jooq.meta.postgres.PostgresDatabase")
                            .withInputSchema(extension.inputSchema)
                            .withExcludes(extension.excludes)
                    )
                    .withGenerate(extension.generate)
                    .withTarget(
                        Target()
                            .withDirectory(outputDirectory.asFile.get().absolutePath)
                            .withPackageName(extension.packageName)
                    )
            )

        try {
            GenerationTool.generate(jooqConf)
        } catch (e: Exception) {
            if (generatorName == "org.jooq.codegen.KotlinGenerator") {
                logger.error("KotlinGenerator failed during execution: ${e.message}")
                logger.warn("Attempting fallback to JavaGenerator...")

                // Create new configuration with JavaGenerator
                val fallbackConf: Configuration = Configuration()
                    .withJdbc(
                        Jdbc()
                            .withDriver("org.postgresql.Driver")
                            .withUrl(container.jdbcUrl)
                            .withUser(container.username)
                            .withPassword(container.password)
                    )
                    .withGenerator(
                        Generator()
                            .withStrategy(Strategy().withName("org.jooq.codegen.DefaultGeneratorStrategy"))
                            .withName("org.jooq.codegen.JavaGenerator")
                            .withDatabase(
                                Database()
                                    .withName("org.jooq.meta.postgres.PostgresDatabase")
                                    .withInputSchema(extension.inputSchema)
                                    .withExcludes(extension.excludes)
                            )
                            .withGenerate(extension.generate)
                            .withTarget(
                                Target()
                                    .withDirectory(outputDirectory.asFile.get().absolutePath)
                                    .withPackageName(extension.packageName)
                            )
                    )

                try {
                    GenerationTool.generate(fallbackConf)
                    logger.info("Successfully generated code using JavaGenerator fallback")
                } catch (fallbackException: Exception) {
                    logger.error("JavaGenerator fallback also failed: ${fallbackException.message}")
                    throw fallbackException
                }
            } else {
                // JavaGenerator failed, no fallback available
                throw e
            }
        }
    }

    private fun validateGeneratorWithFallback(primaryGenerator: String): String {
        try {
            // Check if the generator class exists in classpath
            Class.forName(primaryGenerator)
            logger.debug("Generator class validated: $primaryGenerator")
            return primaryGenerator
        } catch (e: ClassNotFoundException) {
            logger.warn("Generator class not found: $primaryGenerator")
            logger.warn("Falling back to JavaGenerator. Error: ${e.message}")
            return "org.jooq.codegen.JavaGenerator"
        }
    }
}


class KPostgreSQLContainer(imageName: String) : PostgreSQLContainer<KPostgreSQLContainer>(
    DockerImageName.parse(imageName)
)