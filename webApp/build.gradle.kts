import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import groovy.json.JsonOutput
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    js {
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))

            implementation(libs.compose.ui)
        }
    }
}

val workerBundle = project(":shared").layout.buildDirectory.dir("kotlin-webpack/js/productionExecutable")
tasks.withType<ProcessResources>().matching {
    it.name == "jsProcessResources" || it.name == "wasmJsProcessResources"
}.configureEach {
    dependsOn(":shared:jsBrowserProductionWebpack")
    from(workerBundle) {
        into("article-worker")
        include("*.js")
    }
}

// Only distributable builds install a worker, so development reloads stay live.
tasks.withType<Sync>().matching { it.name.contains("Browser") && it.name.endsWith("Distribution") }.configureEach {
    val template = layout.projectDirectory.file("src/offline/service-worker.js")
    inputs.file(template)
    doLast {
        val root = destinationDir
        val index = root.resolve("index.html")
        val registration = """<script>if ('serviceWorker' in navigator) navigator.serviceWorker.register('./service-worker.js');</script>"""
        val html = index.readText()
        if (!html.contains(registration)) index.writeText(html.replace("</body>", "$registration\n</body>"))

        val assets = root.walkTopDown().filter {
            it.isFile && it.name != "service-worker.js" && it.extension != "map"
        }.map { it.relativeTo(root).invariantSeparatorsPath }.sorted().toList()
        val digest = MessageDigest.getInstance("SHA-256")
        for (asset in assets) {
            digest.update(asset.toByteArray())
            root.resolve(asset).inputStream().use { input ->
                DigestInputStream(input, digest).transferTo(OutputStream.nullOutputStream())
            }
        }
        val version = digest.digest().joinToString("") { "%02x".format(it) }
        root.resolve("service-worker.js").writeText(template.asFile.readText()
            .replace("__VERSION__", version).replace("__ASSETS__", JsonOutput.toJson(assets)))
    }
}
