import net.minecraftforge.renamer.gradle.RenamerExtension

plugins {
    id("java")
    id("net.minecraftforge.gradle")
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

val mcCompat: String = sc.properties["mod.mc_compat"]
val jarSuffix: String = sc.properties["mod.jar_suffix"]
val javaRelease = (sc.properties["mod.java_version"] as String).toInt()
val forgeDep: String = sc.properties["deps.forge"]
val forgeRange: String = sc.properties["deps.forge_range"]
val loaderRange: String = sc.properties["deps.loader_range"]
val mcVer = sc.current.version
val unobfuscated = mcVer.substringBefore(".").toInt() >= 26
val isSrg = !unobfuscated && sc.eval(mcVer, "<=1.20.4")
val is116 = mcVer == "1.16.5"

stonecutter {
    constants["fabric"] = false
    constants["forge"] = true
    constants["neoforge"] = false
}

if (isSrg) {
    apply(plugin = "net.minecraftforge.renamer")
}

version = "$modVersion+$jarSuffix"
group = property("mod.group") as String
base.archivesName.set(modId)

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaRelease)
    targetCompatibility = JavaVersion.toVersion(javaRelease)
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaRelease))
    }
}

minecraft {
    if (!unobfuscated) {
        mappings("official", mcVer)
    }
}

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    mavenCentral()
}

val mcDep = minecraft.dependency("net.minecraftforge:forge:$forgeDep")

dependencies {
    implementation(mcDep)
    compileOnly("org.jspecify:jspecify:1.0.0")
}

val distJarTask = if (isSrg) {
    val renamer = extensions.getByType<RenamerExtension>()
    renamer.mappings(mcDep.toSrg)
    tasks.named<Jar>("jar") {
        archiveClassifier.set("dev")
    }
    renamer.classes(tasks.named<Jar>("jar")) {
        archiveClassifier.set("")
    }
} else {
    tasks.named("jar")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    if (javaRelease >= 9) {
        options.release.set(javaRelease)
    }
    options.forkOptions.memoryMaximumSize = "256m"
    if (is116) {
        // 1.16.5-forge uses MCP package names; share pure-Java core/storage/util + dedicated src-forge-116
        setSource(files(
            rootProject.file("src-forge-116/java"),
            fileTree(rootProject.file("src/main/java")) {
                include("dev/semisaint/unusualachievements/core/**")
                include("dev/semisaint/unusualachievements/storage/**")
                include("dev/semisaint/unusualachievements/util/**")
                exclude("**/CardTheme.java", "**/ModLog.java")
            }
        ))
    } else {
        exclude("**/mixin/**")
    }
}

tasks.withType<ProcessResources>().configureEach {
    val props = mapOf(
        "id" to modId,
        "name" to modName,
        "version" to modVersion,
        "minecraft" to mcCompat,
        "loader_id" to "forge",
        "loader_dep_range" to forgeRange,
        "loader_range" to loaderRange
    )
    inputs.properties(props)
    exclude("fabric.mod.json", "META-INF/neoforge.mods.toml", "$modId.mixins.json")
    filesMatching("META-INF/mods.toml") { expand(props) }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
}

tasks.register<Copy>("dist") {
    dependsOn(distJarTask)
    from(distJarTask)
    into(rootProject.file("dist"))
}
