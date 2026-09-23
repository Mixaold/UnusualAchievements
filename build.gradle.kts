plugins {
    // Applies EITHER net.fabricmc.fabric-loom-remap (obfuscated nodes) OR net.fabricmc.fabric-loom
    // (unobfuscated nodes) automatically, based on comparing the active Stonecutter node's version
    // against "26". See MINECRAFT - TestRig\docs\build-template.md Q1.
    id("dev.kikugie.loom-back-compat")
    id("maven-publish")
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

val fabricLoader = property("deps.fabric_loader") as String
val fabricApi: String = sc.properties["deps.fabric_api"]

val mcCompat: String = sc.properties["mod.mc_compat"]
val jarSuffix: String = sc.properties["mod.jar_suffix"]
val javaVersionStr: String = sc.properties["mod.java_version"]
val javaRelease = javaVersionStr.toInt()

// Same threshold loom-back-compat itself uses (Stonecutter version >= 26 => unobfuscated).
val unobfuscated = sc.current.version.substringBefore(".").toInt() >= 26

version = "$modVersion+$jarSuffix"
group = property("mod.group") as String
base.archivesName.set(modId)

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")

    // Obfuscated (1.21.x) nodes need a mapping set to turn intermediary names back into
    // net.minecraft.* names. Unobfuscated (26.x) nodes ship Mojang's real names already and must
    // NOT declare a mappings() dependency.
    if (!unobfuscated) {
        mappings(loom.officialMojangMappings())
    }

    modImplementation("net.fabricmc:fabric-loader:$fabricLoader")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApi")
}

loom {
    splitEnvironmentSourceSets()

    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["client"])
        }
    }

    runConfigs.all {
        runDir = "../../run/${sc.current.version}"
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaRelease)
    targetCompatibility = JavaVersion.toVersion(javaRelease)
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaRelease))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaRelease)
    // Cross-toolchain compiles (Java 21 nodes under the Java 25 Gradle daemon) always fork a worker
    // JVM; capping its heap keeps it well inside this machine's fixed, easily-exhausted commit
    // charge limit (see PC limits in the porting playbook) instead of taking Gradle's ~512m default.
    options.forkOptions.memoryMaximumSize = "256m"
}

// Only the 1.21.1 node (MC 1.21-1.21.1) carries a mixin: it is compiled against Fabric API
// 0.102.0+1.21, which has no ServerLivingEntityEvents.AFTER_DAMAGE, so LivingEntityDamageMixin
// stands in for it (see docs/port-notes.md; BetterMobParticles hit the exact same gap and fixed it
// the same way - down to this exact "no mixin config at all on other nodes" approach, adopted here
// after that mod's own review flagged an always-present-but-empty mixin config as needless surface
// area). Every other node ships NO mixin config at all - the same as the original 26.2 mod.
val hasMixins = sc.current.version == "1.21.1"

tasks.processResources {
    val props = mapOf(
        "id" to modId,
        "name" to modName,
        "version" to modVersion,
        "minecraft" to mcCompat,
        "java" to ">=$javaRelease",
        "loader" to fabricLoader,
        // Compiled against the LOWEST Fabric API in this node's range (see stonecutter.properties.toml
        // comments / dependency-table.md); the +mc suffix isn't part of the fabric.mod.json constraint.
        "fabric_api_min" to fabricApi.substringBefore("+"),
        "compat_level" to if (javaRelease >= 25) "JAVA_25" else "JAVA_21",
        // Whole "mixins" entry (incl. the leading newline) or nothing, so nodes without a mixin get
        // exactly the original fabric.mod.json layout.
        "mixins_entry" to if (hasMixins) "\n\t\"mixins\": [\n\t\t\"unusualachievements.mixins.json\"\n\t]," else ""
    )
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
    filesMatching("*.mixins.json") { expand(props) }
    if (!hasMixins) {
        exclude("unusualachievements.mixins.json")
    }
}

tasks.jar {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
    repositories {
        // Add repositories to publish to here.
    }
}
