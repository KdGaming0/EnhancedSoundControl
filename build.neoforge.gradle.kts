plugins {
    id("net.neoforged.moddev")
    id("me.modmuss50.mod-publish-plugin")
}

// Projects are `<minecraft>-<loader>`; read the `["<minecraft>"]` section of stonecutter.properties.toml
val minecraftSection: String = sc.current.project.substringBeforeLast('-')
sc.properties.tags(listOf(minecraftSection))

// DO NOT set group = ...!
version = "${property("mod.version")}+${sc.current.version}-neoforge"
base.archivesName = property("mod.id") as String

val requiredJava: JavaVersion = JavaVersion.VERSION_25

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

repositories {
    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven") { name = "Modrinth" }
        }
        filter { includeGroup("maven.modrinth") }
    }

    maven {
        url = uri("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1")
    }

    // Enhanced UI is only published there
    exclusiveContent {
        forRepository {
            maven("https://maven.kdhub.dev/releases") { name = "KdHub" }
        }
        filter { includeGroup("com.github.kdgaming0") }
    }
}

neoForge {
    version = property("deps.neoforge") as String

    runs {
        register("client") {
            client()
            gameDirectory = rootProject.file("run") // Shares the run directory with every version and loader
            jvmArgument("-Dmixin.debug.export=true") // Exports transformed classes for debugging
        }
    }

    mods {
        register(property("mod.id") as String) {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
    // Both embedded, like `include` on Fabric
    val enhancedUi = "com.github.kdgaming0:enhanced-ui-neoforge:" +
            "${property("deps.enhanced_ui")}+$minecraftSection"
    implementation(enhancedUi)
    jarJar(enhancedUi)

    implementation("maven.modrinth:midnightlib:${property("deps.midnightlib_version")}-neoforge")
    jarJar("maven.modrinth:midnightlib:${property("deps.midnightlib_version")}-neoforge")

    runtimeOnly("me.djtheredstoner:DevAuth-neoforge:1.2.2")
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.debugOptions.debugLevel = "source,lines"
    }

    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_range")
            register("neoforge", "deps.neoforge")
            register("enhanced_ui", "deps.enhanced_ui")
        }

        filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
        exclude("fabric.mod.json")

        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }
    }

    // Builds the version into a shared folder in `build/libs/${mod version}/`
    register<Copy>("buildAndCollect") {
        group = "build"

        from(jar.map { it.archiveFile }, named<Jar>("sourcesJar").map { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${project.property("mod.version")}"))
        dependsOn("build")
    }
}

if (sc.current.version in compatibleVersions) {
    val changelogFile = rootProject.file("CHANGELOG.md")
    val releaseSectionRegex = Regex("""(?ms)^#{1,2}\s+(?:Update\s+)?\d[^\n]*.*?(?=^#{1,2}\s+(?:Update\s+)?\d|\z)""")

    val publishChangelog = changelogFile.takeIf(File::exists)
        ?.readText()
        ?.let { releaseSectionRegex.find(it)?.value?.trim() }
        ?.takeIf(String::isNotBlank)
        ?: "No changelog provided."

    publishMods {
        file.set(tasks.jar.flatMap { it.archiveFile })
        additionalFiles.from(tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile })

        displayName.set("${property("mod.name")} v${property("mod.version")} for mc${sc.current.version} (NeoForge)")
        version.set("v${property("mod.version")}-mc${sc.current.version}-neoforge")
        changelog.set(publishChangelog)
        type.set(STABLE)
        modLoaders.add("neoforge")

        dryRun.set(providers.environmentVariable("MODRINTH_TOKEN").getOrNull() == null)

        val modrinthId = providers.gradleProperty("publish.modrinth").orNull
        if (!modrinthId.isNullOrEmpty()) {
            modrinth {
                projectId.set(modrinthId)
                accessToken.set(providers.environmentVariable("MODRINTH_TOKEN"))
                minecraftVersions.addAll(compatibleVersions)
                embeds   { slug = "codAaoxh" } // MidnightLib
            }
        }

        val curseforgeId = providers.gradleProperty("publish.curseforge").orNull
        if (!curseforgeId.isNullOrEmpty()) {
            curseforge {
                projectId.set(curseforgeId)
                accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
                minecraftVersions.addAll(compatibleVersions)
                client.set(true)
                embeds   { slug = "midnightlib" } // MidnightLib
            }
        }
    }
}
