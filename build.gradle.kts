import java.util.zip.ZipFile

plugins {
    java
    id("com.gtnewhorizons.retrofuturagradle") version "2.0.5"
}

group = "dev.jdtgtnh"
version = providers.gradleProperty("modVersion").get()

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
    withSourcesJar()
}

minecraft {
    mcVersion.set("1.7.10")
    mcpMappingChannel.set("stable")
    mcpMappingVersion.set("12")
    useForgeEmbeddedMappings.set(false)
    jvmLanguageVersion.set(JavaLanguageVersion.of(17))
    javaCompatibilityVersion.set(8)
}

repositories { mavenCentral() }

dependencies { testImplementation("junit:junit:4.13.2") }

val instance = providers.gradleProperty("gtnhInstance").orElse(providers.environmentVariable("GTNH_INSTANCE"))
val apiMods = listOf("CoFHCore", "NotEnoughItems", "CodeChickenCore", "Waila", "BaublesExpanded",
    "gregtech", "gtnhlib", "etfuturum", "guidenh", "+unimixins-all",
    "industrialcraft-2", "appliedenergistics2", "structurelib", "modularui", "modularui2", "OpenComputers",
    "cropsnh", "IguanaTweaksTConstruct", "ServerUtilities")
val modsDir = instance.map {
    val dir = file(it)
    if (dir.resolve(".minecraft").isDirectory) dir.resolve(".minecraft/mods") else dir.resolve("mods")
}
if (instance.isPresent) {
    dependencies {
        compileOnly(fileTree(modsDir) { apiMods.forEach { include("${it}-*.jar") } })
    }
}
tasks.named<JavaCompile>("compileJava") {
    doFirst {
        val jars = modsDir.orNull?.listFiles()?.map { it.name }
            ?: throw GradleException("Set GTNH_INSTANCE or -PgtnhInstance to a GTNH 2.9.3 or 2.9.2 instance or its .minecraft folder.")
        val missing = apiMods.filter { mod -> jars.none { it.startsWith("$mod-") && it.endsWith(".jar") } }
        if (missing.isNotEmpty()) throw GradleException("Missing GTNH libraries in ${modsDir.get()}: $missing")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    // GT names are stable. Equipment mixins list both MCP and SRG selectors explicitly.
    options.compilerArgs.add("-proc:none")
}

// Forge 1614 calls Pack200, removed from JDK 14. Compile against the Java 8 standard library.
tasks.named<JavaCompile>("compilePatchedMcJava") { options.release.set(8) }
tasks.named<JavaCompile>("compileJava") { options.release.set(8) }
tasks.named<JavaCompile>("compileTestJava") { options.release.set(8) }
tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("mcmod.info") { expand("version" to project.version) }
}
tasks.withType<org.gradle.jvm.tasks.Jar>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}
tasks.jar {
    manifest.attributes["FMLCorePlugin"] = "dev.jdtgtnh.asm.EquipmentHooks"
    manifest.attributes["FMLCorePluginContainsFMLMod"] = "true"
    manifest.attributes["Implementation-Version"] = project.version.toString()
    manifest.attributes["Implementation-License"] = "GPL-3.0-only"
    into("META-INF") { from("LICENSE", "LICENSE-GTNH-template.txt", "NOTICE.md") }
}
tasks.assemble { dependsOn("reobfJar") }
tasks.register<JavaExec>("gooRegression") {
    group = "verification"
    dependsOn("testClasses")
    classpath = sourceSets["test"].output + sourceSets["main"].output
    mainClass.set("dev.jdtgtnh.core.GooRegression")
}
tasks.test { useJUnit() }
tasks.check { dependsOn("gooRegression") }

// Opt in with -PincludeQa qaProbeJar. Never package an automated player in the normal mod.
if (providers.gradleProperty("includeQa").isPresent) {
    val qa = sourceSets.create("qa") {
        compileClasspath += sourceSets["main"].output + sourceSets["main"].compileClasspath
        compileClasspath += fileTree(modsDir) { include("TConstruct-*.jar") }
    }
    tasks.named<JavaCompile>(qa.compileJavaTaskName) { options.release.set(8) }
    // Give SpecialSource both sides of the inheritance tree in the same input.
    // A reference classpath alone can miss overrides when the main jar has just been rebuilt.
    tasks.register<Jar>("qaMappingJar") {
        archiveClassifier.set("qa-mapping-dev")
        destinationDirectory.set(layout.buildDirectory.dir("qa/intermediates"))
        from(sourceSets["main"].output.classesDirs, qa.output.classesDirs)
    }
    val mapped = tasks.named<com.gtnewhorizons.retrofuturagradle.mcp.ReobfuscatedJar>("reobfQaMappingJar") {
        archiveClassifier.set("qa-mapping")
        destinationDirectory.set(layout.buildDirectory.dir("qa/intermediates"))
    }
    for (probe in listOf("DedicatedProbe", "LoopbackClient")) {
        tasks.register<Jar>("qa" + probe + "Jar") {
            group = "verification"
            archiveClassifier.set("qa-" + probe)
            destinationDirectory.set(layout.buildDirectory.dir("qa"))
            dependsOn(mapped)
            from(mapped.flatMap { it.archiveFile }.map { zipTree(it.asFile) }) {
                include("dev/jdtprobe/" + probe + "*.class")
            }
        }
    }
    tasks.register<Jar>("qaProbeJar") {
        group = "verification"
        description = "Build the isolated integration test mod, without any production classes."
        archiveClassifier.set("qa")
        destinationDirectory.set(layout.buildDirectory.dir("qa"))
        dependsOn(mapped)
        from(mapped.flatMap { it.archiveFile }.map { zipTree(it.asFile) }) {
            include("dev/jdtprobe/**")
        }
        doLast {
            ZipFile(archiveFile.get().asFile).use { jar ->
                val probe = jar.getInputStream(jar.getEntry("dev/jdtprobe/WorldProbe.class")).readBytes()
                    .toString(Charsets.ISO_8859_1)
                check("func_145845_h" in probe && "updateEntity" !in probe && "updateTick" !in probe) {
                    "The test mod did not receive the 1.7.10 method mappings."
                }
                check(jar.getEntry("dev/jdtgtnh/JustDireThings.class") == null)
            }
        }
    }
}
