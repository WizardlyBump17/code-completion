plugins {
    id("java")
    alias(libs.plugins.intellijPlatform)
}

group = "com.wizardlybump17"
version = "0.1.0"

repositories {
    mavenCentral()

    intellijPlatform {
        releases()
        jetbrainsRuntime()
        intellijDependencies()
    }
}

dependencies {
    intellijPlatform {
        intellijIdea(libs.versions.idea.get()) {
            useInstaller.set(false)
        }
    }

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

intellijPlatform {
    pluginVerification {
        ides {
            recommended()
        }
    }
}

java {
    withSourcesJar()

    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

tasks {
    test {
        useJUnitPlatform()
    }

    compileJava {
        options.encoding = Charsets.UTF_8.name()
    }

    patchPluginXml {
        sinceBuild.set("261")
        untilBuild.set("261.*")
    }

    runIde {
        jvmArgs("-Didea.log.debug.categories=#com.wizardlybump17.codecompletion")
    }
}