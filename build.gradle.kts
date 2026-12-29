plugins {
    id("java")
}

group = "net.lightblockcrafting"
version = "1.1.0"

// The plugin is compiled against the oldest supported server, so newer API can't slip in by
// accident. The binaryCompatibility task checks the finished jar against the newest one as well.
val oldestPaperApi = "1.19.4-R0.1-SNAPSHOT"
val checkedPaperApis = listOf(oldestPaperApi, "1.20.6-R0.1-SNAPSHOT", "1.21.11-R0.1-SNAPSHOT", "26.3.build.278-stable")

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$oldestPaperApi")

    testImplementation("io.papermc.paper:paper-api:$oldestPaperApi")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.mockito:mockito-core:5.25.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(17)
}

tasks.processResources {
    val props = mapOf("version" to version)
    inputs.properties(props)
    filteringCharset = "UTF-8"
    filesMatching("plugin.yml") {
        expand(props)
    }
}

tasks.jar {
    archiveBaseName.set("LightBlockCrafting")
    archiveClassifier.set("")
}

tasks.test {
    useJUnitPlatform()
}

// Every class, method and field the plugin uses must exist in each supported Paper version -
// compiling against one of them does not prove that for the others.
val binaryCompatibility = tasks.register("binaryCompatibility") {
    group = "verification"
    description = "Checks every server API member the plugin jar uses against the supported Paper versions."
    val pluginJar = tasks.jar.flatMap { it.archiveFile }
    inputs.file(pluginJar)
    val java25 = javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) }
    val checker = layout.projectDirectory.file("gradle/binary-check/BinCheck.java").asFile
    val output = layout.buildDirectory.dir("binary-check")
    doLast {
        checkedPaperApis.forEach { version ->
            val api = configurations.detachedConfiguration(dependencies.create("io.papermc.paper:paper-api:$version")).resolve()
            val list = output.get().file("paper-api-$version.txt").asFile
            list.parentFile.mkdirs()
            list.writeText(api.joinToString("\n") { it.absolutePath })
            val result = providers.exec {
                commandLine(java25.get().executablePath.asFile.absolutePath, checker.absolutePath,
                        "net/lightblockcrafting/", pluginJar.get().asFile.absolutePath, list.absolutePath)
                isIgnoreExitValue = true
            }
            logger.lifecycle(result.standardOutput.asText.get().trim())
            if (result.result.get().exitValue != 0) {
                throw GradleException("The plugin jar uses API that Paper $version does not have - see above.")
            }
        }
    }
}

tasks.check {
    dependsOn(binaryCompatibility)
}

// Read by CI to check a release tag against the project version - see
// .github/workflows/release.yml.
tasks.register("printVersion") {
    group = "help"
    description = "Prints the project version (used by the CI release tag check)."
    val projectVersion = project.version.toString()
    doLast { println(projectVersion) }
}
