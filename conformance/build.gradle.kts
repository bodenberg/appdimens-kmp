/**
 * Answers the shared AppDimens conformance cases (github.com/bodenberg/appdimens, `conformance/`)
 * with the sources of this repository, on the JVM and on Kotlin/JS. Run it with `./run.sh`.
 */
plugins { alias(libs.plugins.kotlin.multiplatform) }

repositories {
    maven("https://maven-central.storage-download.googleapis.com/maven2/") // Google's mirror of Maven Central
    mavenCentral()
}

private val libraries = rootDir.parentFile.listFiles { f -> f.name.startsWith("library") && File(f, "src/commonMain").isDirectory }!!.sorted()
private fun sources(set: String) = libraries.map { File(it, "src/$set/kotlin") }.filter { it.isDirectory }

/** Writes a table from every public short name (`sdp`, `asdpPha`, …) to the function that computes it. */
abstract class GenerateNames : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val from: ConfigurableFileCollection
    @get:OutputDirectory abstract val into: DirectoryProperty

    /** `scaled` lives directly in `com.appdimens.kmp.code`. */
    private fun strategyOf(pkg: String) = pkg.substringAfterLast('.').let { if (it == "code") "scaled" else it }

    @TaskAction
    fun run() {
        val declaration = Regex("""^fun Number\.(\w+)\(context: AppDimensContext\): Float""", RegexOption.MULTILINE)
        val byPackage = sortedMapOf<String, MutableSet<String>>()
        from.asFileTree.matching { include("**/code/**/*.kt") }.forEach { file ->
            val text = file.readText()
            val pkg = Regex("""^package ([\w.]+)""", RegexOption.MULTILINE).find(text)?.groupValues?.get(1) ?: return@forEach
            declaration.findAll(text).forEach { byPackage.getOrPut(pkg) { sortedSetOf() } += it.groupValues[1] }
        }
        // One file per package: names such as `hei` exist in every strategy.
        byPackage.forEach { (pkg, names) ->
            val strategy = strategyOf(pkg)
            into.file("$strategy.kt").get().asFile.writeText(buildString {
                appendLine("package com.appdimens.kmp.custom\n\nimport com.appdimens.kmp.core.AppDimensContext\nimport $pkg.*")
                appendLine("\ninternal val ${strategy}Names: Map<String, (Number, AppDimensContext) -> Float> = mapOf(")
                names.forEach { appendLine("    \"$it\" to { n, c -> n.$it(c) },") }
                appendLine(")")
            })
        }
        into.file("ShortNames.kt").get().asFile.writeText(
            "package com.appdimens.kmp.custom\n\ninternal val shortNames = mapOf(" +
                byPackage.keys.joinToString { strategyOf(it).let { s -> "\"$s\" to ${s}Names" } } + ")\n",
        )
    }
}

val generateNames = tasks.register<GenerateNames>("generateNames") {
    from.from(sources("commonMain"))
    into.set(layout.buildDirectory.dir("generated/names"))
}

kotlin {
    compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes")
    jvm()
    js {
        nodejs()
        binaries.executable()
    }
    sourceSets {
        commonMain {
            kotlin.srcDirs(sources("commonMain"))
            kotlin.srcDir(generateNames)
            dependencies {
                implementation(libs.kotlinx.atomicfu)
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        // The Compose glue (CompositionLocals.*.kt) is the only platform code left out.
        jvmMain { kotlin.srcDirs(sources("jvmMain")); kotlin.exclude("**/CompositionLocals.*") }
        jsMain { kotlin.srcDirs(sources("webMain")); kotlin.exclude("**/CompositionLocals.*") }
    }
}

tasks.register<JavaExec>("jvmConformance") {
    description = "Answers the cases of -Prequests in the file -Panswers."
    val main = kotlin.jvm().compilations.getByName("main")
    classpath(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass.set("com.appdimens.kmp.custom.MainKt")
    args(providers.gradleProperty("requests").getOrElse(""), providers.gradleProperty("answers").getOrElse(""))
}
