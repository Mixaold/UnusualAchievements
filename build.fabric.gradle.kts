plugins {
    id("dev.kikugie.loom-back-compat")
}

stonecutter {
    constants["fabric"] = true
    constants["forge"] = false
    constants["neoforge"] = false
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

val fabricLoader = property("deps.fabric_loader") as String
val fabricApi: String = sc.properties["deps.fabric_api"]

val mcCompat: String = sc.properties["mod.mc_compat"]
val jarSuffix: String = sc.properties["mod.jar_suffix"]
val javaRelease = (sc.properties["mod.java_version"] as String).toInt()
val mcVer = sc.current.version
val unobfuscated = mcVer.substringBefore(".").toInt() >= 26
val is116 = mcVer == "1.16.5"
val hasDamageMixin = !unobfuscated && sc.eval(mcVer, "<=1.21.1")
val hasChatMixin = !unobfuscated && sc.eval(mcVer, "<=1.18.2")
val hasMixins = hasDamageMixin || hasChatMixin

version = "$modVersion+$jarSuffix"
group = property("mod.group") as String
base.archivesName.set(modId)

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVer")
    if (!unobfuscated) {
        mappings(loom.officialMojangMappings())
    }
    modImplementation("net.fabricmc:fabric-loader:$fabricLoader")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApi")
    compileOnly("org.jspecify:jspecify:1.0.0")
}

loom {
    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
        }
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
    if (javaRelease >= 9) {
        options.release.set(javaRelease)
    }
    options.forkOptions.memoryMaximumSize = "256m"
}

tasks.withType<ProcessResources>().configureEach {
    val compatLevel = when {
        javaRelease >= 25 -> "JAVA_25"
        javaRelease >= 21 -> "JAVA_21"
        javaRelease >= 17 -> "JAVA_17"
        else -> "JAVA_8"
    }
    val fabricApiId = if (is116) "fabric" else "fabric-api"
    val fabricApiMin = if (is116) "*" else ">=${fabricApi.substringBefore("+")}"
    val mixinsList = buildList {
        if (hasDamageMixin) add("\"LivingEntityDamageMixin\"")
        if (hasChatMixin) add("\"ServerGamePacketListenerChatMixin\"")
    }.joinToString(",\n\t\t")
    val props = mapOf(
        "id" to modId,
        "name" to modName,
        "version" to modVersion,
        "minecraft" to mcCompat,
        "java" to ">=$javaRelease",
        "loader" to fabricLoader,
        "fabric_api_id" to fabricApiId,
        "fabric_api_min" to fabricApiMin,
        "compat_level" to compatLevel,
        "mixins_entry" to if (hasMixins) "\n\t\"mixins\": [\n\t\t\"$modId.mixins.json\"\n\t]," else "",
        "mixins_list" to mixinsList
    )
    inputs.properties(props)
    exclude("META-INF/mods.toml", "META-INF/neoforge.mods.toml")
    if (!hasMixins) {
        exclude("$modId.mixins.json")
    }
    filesMatching("fabric.mod.json") { expand(props) }
    filesMatching("*.mixins.json") { expand(props) }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
}

val finalJar = tasks.named(if (unobfuscated) "jar" else "remapJar")
tasks.register<Copy>("dist") {
    dependsOn(finalJar)
    from(finalJar)
    into(rootProject.file("dist"))
}
