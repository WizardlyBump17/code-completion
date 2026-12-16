plugins {
    id("java")
}

group = "com.wizardlybump17"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks{
    test {
        useJUnitPlatform()
    }

    compileJava {
        options.encoding = Charsets.UTF_8.name()
    }

    java {
        withSourcesJar()

        toolchain {
            languageVersion.set(JavaLanguageVersion.of(25))
        }
    }
}