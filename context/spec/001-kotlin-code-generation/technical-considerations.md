# Technical Specification: Generate Kotlin jOOQ Classes

- **Functional Specification:** `context/spec/001-kotlin-code-generation/functional-spec.md`
- **Status:** Draft
- **Author(s):** Poe

---

## 1. High-Level Technical Approach

This feature adds automatic detection of Kotlin vs Java projects and configures the appropriate jOOQ code generator accordingly. The implementation will:

1. Detect which Gradle plugins are applied to the project (`kotlin` vs `java`) at task execution time
2. Automatically select `org.jooq.codegen.KotlinGenerator` for Kotlin projects or `org.jooq.codegen.JavaGenerator` for Java projects
3. Allow manual override via the existing `generatorName` configuration property
4. Implement two-stage fallback (class availability check + runtime error handling) if `KotlinGenerator` fails
5. Fix task dependency resolution to handle projects without both compile tasks

**Affected Systems:**
- `JooqDockerGeneratorPlugin.kt` - Plugin registration and task dependencies
- `JooqDockerGeneratorExtension.kt` - Configuration model
- `JooqGeneratorTask` (inner class in plugin file) - Code generation logic

---

## 2. Proposed Solution & Implementation Plan (The "How")

### 2.1 Component Changes

#### **File 1: `JooqDockerGeneratorExtension.kt`**

**Location:** `plugin/src/main/kotlin/com/provectus/plugin/generator/JooqDockerGeneratorExtension.kt:6`

**Change:** Modify the default value for `generatorName` to enable auto-detection

```kotlin
// Current:
var generatorName: String = "org.jooq.codegen.KotlinGenerator"

// New:
var generatorName: String? = null  // null = auto-detect
```

**Rationale:** A `null` value signals that auto-detection should be used, while any non-null value acts as an explicit override.

---

#### **File 2: `JooqDockerGeneratorPlugin.kt`**

**Location:** `plugin/src/main/kotlin/com/provectus/plugin/generator/JooqDockerGeneratorPlugin.kt`

**Change 1 - Fix Task Dependencies (lines 23-24):**

```kotlin
// Current:
project.tasks.getByName("compileKotlin").dependsOn(generateTask)
project.tasks.getByName("compileJava").dependsOn(generateTask)

// New:
project.afterEvaluate {
    project.tasks.findByName("compileKotlin")?.dependsOn(generateTask)
    project.tasks.findByName("compileJava")?.dependsOn(generateTask)
}
```

**Rationale:**
- `findByName()` returns null if task doesn't exist (instead of throwing)
- `afterEvaluate` ensures all plugins have been applied before checking
- Safe navigation `?.` prevents null pointer exceptions

**Change 2 - Add Plugin Detection Logic (new method):**

Add a new private helper method after the `apply()` method:

```kotlin
private fun determineGenerator(project: Project, configuredGenerator: String?): String {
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
```

**Rationale:**
- Uses Gradle's standard `PluginManager.hasPlugin()` API
- Checks for all common Kotlin plugin variants (JVM, Android, Multiplatform)
- Kotlin takes precedence if both plugins are present
- Provides safe default fallback

---

#### **File 3: `JooqGeneratorTask` (inner class in `JooqDockerGeneratorPlugin.kt`)**

**Location:** Task class within the plugin file, specifically the `codeGenerate()` method (lines 57-86)

**Change - Refactor Code Generation with Fallback:**

Split the `codeGenerate()` method into multiple focused methods:

```kotlin
private fun codeGenerate(container: KPostgreSQLContainer) {
    logger.info("Started code generation to ${outputDirectory.asFile.get().absolutePath}")

    val detectedGenerator = determineGenerator(project, extension.generatorName)
    val generatorToUse = validateGeneratorWithFallback(detectedGenerator)

    logger.info("Using jOOQ generator: $generatorToUse")
    executeCodeGeneration(generatorToUse, container)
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
                .withName(generatorName)  // Use determined generator
                .withDatabase(
                    Database()
                        .withName("org.jooq.meta.postgres.PostgresDatabase")
                        .withInputSchema(extension.inputSchema)
                        .withExcludes(extension.excludes)
                )
                .withGenerate(extension.generate)
                .withTarget(
                    Target()
                        .withPackageName(extension.packageName)
                        .withDirectory(outputDirectory.asFile.get().absolutePath)
                )
        )

    try {
        GenerationTool.generate(jooqConf)
        logger.info("Code generation completed successfully with $generatorName")
    } catch (e: Exception) {
        // Runtime fallback if KotlinGenerator fails during generation
        if (generatorName == "org.jooq.codegen.KotlinGenerator") {
            logger.error("KotlinGenerator failed: ${e.message}")
            logger.warn("Attempting fallback to JavaGenerator...")

            val fallbackConf = jooqConf.withGenerator(
                jooqConf.generator.withName("org.jooq.codegen.JavaGenerator")
            )

            try {
                GenerationTool.generate(fallbackConf)
                logger.info("Fallback to JavaGenerator succeeded")
            } catch (fallbackException: Exception) {
                logger.error("JavaGenerator fallback also failed: ${fallbackException.message}")
                throw fallbackException
            }
        } else {
            // If JavaGenerator fails, no fallback available
            throw e
        }
    }
}
```

**Rationale:**
- **Two-stage fallback:** First validates class existence, then handles runtime failures
- **Clear separation of concerns:** Detection, validation, and generation are separate methods
- **Comprehensive logging:** Each stage logs its decision and outcome
- **Fallback only for Kotlin:** JavaGenerator has no fallback (it's the last resort)
- **Exception preservation:** Original exception is re-thrown if fallback also fails

---

### 2.2 Logic Flow Diagram

```
User runs build
    ↓
jooqGenerate task executes
    ↓
Check extension.generatorName
    ↓
    ├─→ Non-null? Use configured value
    │
    └─→ Null? Auto-detect:
        ├─→ Has kotlin plugin? → KotlinGenerator
        ├─→ Has java plugin? → JavaGenerator
        └─→ Neither? → JavaGenerator (default)
    ↓
Validate generator class exists
    ↓
    ├─→ Class found? Proceed
    └─→ Class not found? → Fallback to JavaGenerator
    ↓
Execute jOOQ code generation
    ↓
    ├─→ Success? Complete
    └─→ Failure + using Kotlin? → Retry with JavaGenerator
```

---

## 3. Impact and Risk Analysis

### 3.1 System Dependencies

**Dependencies on other components:**
- **Gradle Plugin API:** Uses `PluginManager.hasPlugin()` for detection (stable API since Gradle 2.x)
- **jOOQ Codegen:** Requires jOOQ 3.14.0+ for `KotlinGenerator` support
- **Kotlin Plugin:** Optional dependency; plugin detects its presence but doesn't require it

**Components affected by this change:**
- **Build configuration:** Users may see different generated file extensions (.kt vs .java)
- **Source sets:** Generated files integrate with existing Kotlin/Java source sets
- **Downstream compilation:** `compileKotlin`/`compileJava` tasks consume generated code

**Breaking changes:**
- **None:** Existing configurations with explicit `generatorName` continue to work
- **Behavior change:** Projects without explicit configuration now get auto-detection (improvement, not breakage)

### 3.2 Potential Risks & Mitigations

| Risk | Impact | Probability | Mitigation |
|------|--------|-------------|------------|
| **KotlinGenerator not available in older jOOQ versions** | Build fails with ClassNotFoundException | Medium | Two-stage fallback automatically uses JavaGenerator; log clear warning message |
| **Plugin detection returns incorrect result** | Wrong generator used | Low | Comprehensive checks for multiple plugin IDs; manual override always available |
| **Fallback generates Java files for Kotlin project** | Developer surprise; compilation still works | Low | Clear log messages explain why fallback occurred; documentation provides troubleshooting |
| **Performance overhead from plugin detection** | Slightly slower build | Very Low | Detection is O(1) operation; happens once per build; negligible impact (<1ms) |
| **Multi-module project inconsistency** | Different modules use different generators | Low | Each module detects independently; manual override per module if needed |

### 3.3 Performance Considerations

- **Plugin detection:** ~1ms overhead per build (negligible)
- **Class validation:** ~1ms overhead per build (negligible)
- **Code generation time:** No change; generator selection doesn't affect generation speed
- **Build cache compatibility:** Task inputs include generator name; cache invalidates when generator changes (correct behavior)

---

## 4. Testing Strategy

### 4.1 Unit Tests

**Test file:** `plugin/src/test/kotlin/com/provectus/plugin/generator/PluginDetectionTest.kt` (new)

**Test cases:**
1. ✓ `determineGenerator()` returns KotlinGenerator when only kotlin plugin applied
2. ✓ `determineGenerator()` returns JavaGenerator when only java plugin applied
3. ✓ `determineGenerator()` returns KotlinGenerator when both plugins applied (precedence)
4. ✓ `determineGenerator()` returns JavaGenerator when no plugins applied (default)
5. ✓ `determineGenerator()` returns configured value when explicitly set (override)
6. ✓ `validateGeneratorWithFallback()` returns primary when class exists
7. ✓ `validateGeneratorWithFallback()` returns JavaGenerator when class not found

**Approach:** Use Gradle TestKit to create test projects with different plugin configurations

### 4.2 Integration Tests

**Test file:** `plugin/src/test/kotlin/com/provectus/plugin/generator/CodeGenerationIntegrationTest.kt` (new)

**Test scenarios:**
1. ✓ Kotlin project generates `.kt` files with KotlinGenerator
2. ✓ Java project generates `.java` files with JavaGenerator
3. ✓ Kotlin project with explicit JavaGenerator generates `.java` files (override works)
4. ✓ Fallback scenario: Mock KotlinGenerator failure, verify JavaGenerator used and build succeeds
5. ✓ Verify generated Kotlin code includes nullable types (`String?` for nullable columns)
6. ✓ Verify output directory configuration respected for both generators

**Approach:**
- Use real PostgreSQL container via Testcontainers
- Apply real migrations and verify generated code
- Assert file extensions and content of generated classes

### 4.3 Functional Tests

**Manual testing checklist:**
- [ ] Test with real Kotlin project using the plugin
- [ ] Test with real Java project using the plugin
- [ ] Test manual override in both project types
- [ ] Verify log messages are clear and actionable
- [ ] Test with older jOOQ version (pre-3.14) to verify fallback
- [ ] Test multi-module project with mixed Kotlin/Java modules

### 4.4 Regression Tests

**Ensure no breaking changes:**
- [ ] Existing Java projects with no explicit configuration still work
- [ ] Existing projects with explicit `generatorName` configuration unchanged
- [ ] Generated code structure and package names remain consistent
- [ ] Build performance not degraded

---

## 5. Implementation Checklist

**Phase 1: Core Changes**
- [ ] Modify `JooqDockerGeneratorExtension.generatorName` to nullable String
- [ ] Add `determineGenerator()` method to `JooqDockerGeneratorPlugin`
- [ ] Fix task dependencies with `afterEvaluate` and `findByName`

**Phase 2: Fallback Logic**
- [ ] Add `validateGeneratorWithFallback()` method
- [ ] Refactor `codeGenerate()` to use validation
- [ ] Add `executeCodeGeneration()` with runtime fallback
- [ ] Add comprehensive logging statements

**Phase 3: Testing**
- [ ] Write unit tests for detection logic
- [ ] Write integration tests with real database
- [ ] Perform manual testing with sample projects
- [ ] Run regression tests

**Phase 4: Documentation**
- [ ] Update README.md with auto-detection behavior
- [ ] Document manual override options
- [ ] Add troubleshooting section for fallback scenarios
- [ ] Update example configurations
