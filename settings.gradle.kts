pluginManagement {
    repositories {
        providers.gradleProperty("jdtMirror").orElse(providers.environmentVariable("JDT_MAVEN_MIRROR"))
            .orNull?.let { mirror -> maven { url = file(mirror).toURI() } }
        maven("https://nexus.gtnewhorizons.com/repository/public/") {
            content { includeGroupByRegex("com[.]gtnewhorizons(\\..+)?") }
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

// Optional local Maven mirror. Order matters for RFG's legacy Minecraft repositories.
val mirror = providers.gradleProperty("jdtMirror").orElse(providers.environmentVariable("JDT_MAVEN_MIRROR"))
if (mirror.isPresent) {
    val localUri = file(mirror.get()).toURI()
    gradle.beforeProject {
        repositories.maven { url = localUri }
        repositories.withType<org.gradle.api.artifacts.repositories.MavenArtifactRepository>().all {
            if (name == "log4j2beta9fixed") url = localUri
        }
    }
}

rootProject.name = "justdirethings-gtnh"
