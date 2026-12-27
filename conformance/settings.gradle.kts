// EN Standalone on purpose: it compiles the libraries' sources without Android SDK or Compose.
// PT Independente de propósito: compila os fontes das bibliotecas sem SDK do Android nem Compose.
pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }
dependencyResolutionManagement {
    versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }
}
rootProject.name = "appdimens-kmp-conformance"
