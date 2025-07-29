package com.provectus.plugin.generator

import org.jooq.meta.jaxb.Generate

open class JooqGeneratorExtension {
    var generatorName: String = "org.jooq.codegen.KotlinGenerator"
    var inputSchema = "hopsplatform"
    var excludes = "flyway_schema_history"
    var proxy: String = ""
    var imageName: String = "postgres:15-alpine"
    var packageName: String = ""
    var migrationDir: String = "src/main/resources/db/migration"
    var outputDir: String = "generated/jooq"
    var generate: Generate = Generate()
}
