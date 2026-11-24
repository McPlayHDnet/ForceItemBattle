import xyz.jpenilla.resourcefactory.bukkit.BukkitPluginYaml

plugins {
    `java-library`
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.21"
    id("xyz.jpenilla.run-paper") version "3.0.1" // Adds runServer and runMojangMappedServer tasks for testing
    id("xyz.jpenilla.resource-factory-bukkit-convention") version "1.3.1" // Generates plugin.yml based on the Gradle config
    id("io.freefair.lombok") version "9.0.0"
    id("com.gradleup.shadow") version "9.4.1"
}

group = "forceitembattle"
version = "26.11.1" // year.month.update
description = "ForceItemBattle for McPlayHD.net"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories {
    maven {
        name = "PaperMC"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
    maven {
        name = "CodeMC"
        url = uri("https://repo.codemc.io/repository/maven-public/")
    }
    maven {
        /**
         * url = uri("https://maven.mcplayhd.net/public-releases")
         * url = uri("https://maven.mcplayhd.net/releases")
         * credentials(PasswordCredentials::class)
         */
        name = "mcplayhd"
        url = uri("https://maven.mcplayhd.net/public-releases")
        // credentials(PasswordCredentials::class)
    }
}

// compileOnly: with paperweight's server on the test classpath too, the real Paper classes beat
// MockBukkit's and it dies on "minecraft:attribute points to a registry that is not available yet".
paperweight {
    addServerDependencyTo = configurations.named(JavaPlugin.COMPILE_ONLY_CONFIGURATION_NAME).map { setOf(it) }
}

dependencies {
    paperweight.paperDevBundle("26.3.build.+")
    implementation("org.apache.commons:commons-text:1.13.1")
    implementation("de.threeseconds:FIBServiceClient:1.0.3")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
    testImplementation("org.mockito:mockito-core:5.14.2")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v26.3:4.119.0")
    // MockBukkit's POM declares no Paper API, and paperweight's server is compileOnly (above).
    testImplementation("io.papermc.paper:paper-api:26.3.build.238-stable")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    compileJava {
        options.encoding = Charsets.UTF_8.name() // We want UTF-8 for everything

        options.release = 25
        options.compilerArgs.add("-Xlint:all")
    }
    javadoc {
        options.encoding = Charsets.UTF_8.name() // We want UTF-8 for everything
    }

    test {
        useJUnitPlatform()

        forkEvery = 1

        // Byte Buddy (under Mockito) does not recognise Java 25 yet.
        systemProperty("net.bytebuddy.experimental", "true")

        // Explicit agent silences Mockito's self-attach warning.
        doFirst {
            classpath.files
                .firstOrNull { it.name.startsWith("mockito-core") }
                ?.let { jvmArgs("-javaagent:${it.absolutePath}") }
        }

        testLogging {
            events("failed")
            showStandardStreams = false
        }
    }

    shadowJar {
        relocate("org.openapitools", "forceitembattle.libs.openapitools")
        relocate("okhttp3", "forceitembattle.libs.okhttp3")
        relocate("okio", "forceitembattle.libs.okio")
        relocate("io.gsonfire", "forceitembattle.libs.gsonfire")

        minimize {
            exclude(dependency("de.threeseconds:FIBServiceClient:.*"))
        }

        archiveClassifier.set("")
    }

    build {
        dependsOn(shadowJar)
    }
}

bukkitPluginYaml {
    main = "forceitembattle.ForceItemBattle"
    load = BukkitPluginYaml.PluginLoadOrder.STARTUP
    authors.add("threeseconds")
    authors.add("stupxd")
    authors.add("eltobito")
    apiVersion = "26.1.2"
    commands.register("start")
    commands.register("settings")
    commands.register("skip")
    commands.register("reset")
    commands.register("bp")
    commands.register("result")
    commands.register("items")
    commands.register("info")
    commands.register("infowiki")
    commands.register("spawn")
    commands.register("bed")
    commands.register("pause")
    commands.register("resume")
    commands.register("help")
    commands.register("stats")
    commands.register("top")
    commands.register("pos")
    commands.register("ping")
    commands.register("stoptimer")
    commands.register("teams")
    commands.register("shout")
    commands.register("fixskips")
    commands.register("achievements")
    commands.register("spectate")
    commands.register("forceteam")
    commands.register("vote")
    commands.register("voteskip")
    commands.register("fixlocate")
    commands.register("forceitem")
    commands.register("randomevent")
    commands.register("collection")
    commands.register("checkmods")
}
