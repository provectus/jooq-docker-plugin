# Task List: Generate Kotlin jOOQ Classes

**Feature:** Add automatic detection of Kotlin vs Java projects and configure the appropriate jOOQ code generator

**Target Files:**
- `plugin/src/main/kotlin/com/provectus/plugin/generator/JooqDockerGeneratorPlugin.kt`
- `plugin/src/main/kotlin/com/provectus/plugin/generator/JooqDockerGeneratorExtension.kt`

---

## Slice 1: Fix Task Dependencies (Foundation)

**Goal:** Make the plugin more robust by fixing unsafe task lookups. After this slice, the plugin builds and works correctly on projects that only have Kotlin OR Java plugins (not both).

- [x] **Fix task dependency resolution in `JooqDockerGeneratorPlugin.kt`**
  - [x] Replace `project.tasks.getByName("compileKotlin")` with `project.tasks.findByName("compileKotlin")`
  - [x] Replace `project.tasks.getByName("compileJava")` with `project.tasks.findByName("compileJava")`
  - [x] Wrap both task lookups in `project.afterEvaluate {}` block
  - [x] Use safe navigation `?.dependsOn(generateTask)` for both tasks
  - [x] Test: Build plugin and apply to a Kotlin-only project (should not crash)
  - [x] Test: Build plugin and apply to a Java-only project (should not crash)

---

## Slice 2: Add Auto-Detection (Core Feature - Manual Override Still Works)

**Goal:** Implement automatic generator selection based on project plugins. After this slice, Kotlin projects automatically get `.kt` files, Java projects get `.java` files, and manual override still works.

- [x] **Modify `JooqDockerGeneratorExtension.kt` to support auto-detection**
  - [x] Change `generatorName` property type from `String` to `String?`
  - [x] Change default value from `"org.jooq.codegen.KotlinGenerator"` to `null`
  - [x] Test: Build plugin successfully

- [x] **Add plugin detection logic in `JooqDockerGeneratorPlugin.kt`**
  - [x] Create `determineGenerator(project: Project, configuredGenerator: String?): String` helper method
  - [x] Implement check for explicitly configured generator (return if non-null)
  - [x] Implement `hasKotlinPlugin` check using `project.pluginManager.hasPlugin()` for all Kotlin variants (`org.jetbrains.kotlin.jvm`, `org.jetbrains.kotlin.android`, `org.jetbrains.kotlin.multiplatform`)
  - [x] Implement `hasJavaPlugin` check for Java plugins (`java`, `java-library`)
  - [x] Implement precedence logic: Kotlin > Java > JavaGenerator (default)
  - [x] Test: Build plugin successfully

- [x] **Integrate detection into `JooqGeneratorTask.codeGenerate()` method**
  - [x] At the start of `codeGenerate()`, call `determineGenerator(project, extension.generatorName)` and store result
  - [x] Add log statement: `logger.info("Using jOOQ generator: $generatorToUse")`
  - [x] Pass determined generator to the jOOQ Configuration's `.withName(generatorToUse)`
  - [x] Test: Apply plugin to Kotlin project with no explicit config → verify uses KotlinGenerator
  - [x] Test: Apply plugin to Java project with no explicit config → verify uses JavaGenerator
  - [x] Test: Apply plugin to Kotlin project with explicit `generatorName = "org.jooq.codegen.JavaGenerator"` → verify override works
  - [x] Test: Verify generated `.kt` files appear in output directory for Kotlin projects
  - [x] Test: Verify generated `.java` files appear in output directory for Java projects

---

## Slice 3: Add Graceful Fallback (Reliability Feature)

**Goal:** Handle errors gracefully when KotlinGenerator is not available or fails. After this slice, builds don't fail unexpectedly and users get clear error messages.

- [x] **Add class validation with fallback in `JooqGeneratorTask`**
  - [x] Create `validateGeneratorWithFallback(primaryGenerator: String): String` method
  - [x] Implement `Class.forName(primaryGenerator)` check wrapped in try-catch
  - [x] On `ClassNotFoundException`, log warning with generator name and error message
  - [x] On exception, return `"org.jooq.codegen.JavaGenerator"` as fallback
  - [x] On success, log debug message and return primary generator
  - [x] Test: Build plugin successfully

- [x] **Refactor `codeGenerate()` to use validation**
  - [x] Call `validateGeneratorWithFallback(detectedGenerator)` before code generation
  - [x] Use validated generator in subsequent code
  - [x] Test: Mock scenario where KotlinGenerator class not in classpath → verify fallback to JavaGenerator

- [x] **Add runtime fallback in `JooqGeneratorTask`**
  - [x] Extract code generation logic into `executeCodeGeneration(generatorName: String, container: KPostgreSQLContainer)` method
  - [x] Wrap `GenerationTool.generate()` call in try-catch
  - [x] On exception when using KotlinGenerator:
    - [x] Log error with exception message
    - [x] Log warning about fallback attempt
    - [x] Create new configuration with JavaGenerator
    - [x] Retry generation with fallback config
    - [x] On fallback success, log success message
    - [x] On fallback failure, log error and re-throw exception
  - [x] On exception when using JavaGenerator, re-throw immediately (no fallback)
  - [x] Test: Mock KotlinGenerator runtime failure → verify fallback occurs
  - [x] Test: Verify clear log messages appear in build output
  - [x] Test: Verify build completes successfully with Java files when fallback occurs

---

## Slice 4: Testing and Documentation (Pragmatic Approach)

**Goal:** Verify the feature works and document it. After this slice, the feature is ready to use.

- [ ] **Manual testing with real projects**
  - [ ] Create a test Kotlin project, apply the plugin, run build → verify `.kt` files generated
  - [ ] Create a test Java project, apply the plugin, run build → verify `.java` files generated
  - [ ] Test Kotlin project with manual override (`generatorName = "org.jooq.codegen.JavaGenerator"`) → verify override works
  - [ ] Test the plugin still works with existing projects (regression check)
  - [ ] Verify log messages are clear when auto-detection and fallback occur

- [ ] **Optional: Basic unit test for detection logic**
  - [ ] If you want confidence in the detection logic, create one simple test file with 3-4 test cases for `determineGenerator()`
  - [ ] Skip if you prefer to rely on manual testing

- [x] **Update documentation**
  - [x] Update `README.md`: Add section explaining auto-detection behavior
  - [x] Update `README.md`: Document how to manually override with `generatorName`
  - [x] Update `README.md`: Add note about fallback behavior
  - [x] Update configuration examples
