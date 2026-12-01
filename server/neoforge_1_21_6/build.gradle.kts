plugins {
    id("net.neoforged.moddev") version "2.0.149"
}

java.sourceCompatibility = JavaVersion.VERSION_21
java.targetCompatibility = JavaVersion.VERSION_21

neoForge {
    version = "21.6.20-beta"
}

dependencies {
    val adventure = "net.kyori:adventure-platform-neoforge:6.6.0"
    implementation(adventure)
    jarJar(adventure)
}

tasks {
    processResources {
        filesMatching("META-INF/neoforge.mods.toml") {
            expand("version" to project.version)
        }
    }

    shadowJar {
        from(jarJar)
        archiveFileName.set("[neoforge-1.21.6]AllMusic_Server-${project.version}.jar")
        destinationDirectory.set(rootProject.layout.buildDirectory)
    }
}
