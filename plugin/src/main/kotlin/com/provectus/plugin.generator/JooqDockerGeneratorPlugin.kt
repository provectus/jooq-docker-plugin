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
        project.tasks.getByName("compileKotlin").dependsOn(generateTask)
        project.tasks.getByName("compileJava").dependsOn(generateTask)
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
        logger.info("Started code generation to ${outputDirectory.asFile.get().absolutePath}")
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
                    .withName(extension.generatorName)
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

        GenerationTool.generate(jooqConf)
    }
}


class KPostgreSQLContainer(imageName: String) : PostgreSQLContainer<KPostgreSQLContainer>(
    DockerImageName.parse(imageName)
)