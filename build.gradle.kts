import org.gradle.internal.extensions.core.extra
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.extra
import org.gradle.kotlin.dsl.invoke
import org.gradle.kotlin.dsl.version
import org.gradle.kotlin.dsl.`maven-publish`
import org.gradle.kotlin.dsl.signing

// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    val kotlin_version: String by extra( "2.4.0")
    val compose_version: String by extra("1.10.2")
    val hilt_version: String by extra("2.59.2")
//    rootProject.set("publishable", true)
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven {
            url = uri( "https://plugins.gradle.org/m2/")
        }
    }
    dependencies {
        val nav_version = "2.9.6"
        classpath(libs.gradle)
        classpath("androidx.navigation:navigation-safe-args-gradle-plugin:$nav_version")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlin_version")
        classpath("com.google.dagger:hilt-android-gradle-plugin:$hilt_version")
        classpath(libs.firebase.crashlytics.gradle)
        classpath(libs.gradle.versions.plugin)
        classpath(libs.publish.plugin)
        classpath(libs.org.jacoco.core)
        classpath(libs.org.jacoco.agent)
        classpath(libs.kotlin.gradle.plugin)
        classpath(libs.kotlin.metadata.jvm)
        classpath(libs.google.services) // Google Services plugin
        // NOTE: Do not place your application dependencies here; they belong
        // in the individual module build.gradle files
    }
}

plugins {
    id("com.google.devtools.ksp") version  "2.3.9" apply false
    id("org.jetbrains.kotlin.android") version "2.4.0" apply false
    id("org.jetbrains.kotlin.jvm") version "2.4.0" apply false
    `maven-publish`
    signing
    id("io.github.gradle-nexus.publish-plugin") version "2.0.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.0" apply false // this version matches your Kotlin version
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.0" apply false
}

allprojects {
    apply(plugin =  "jacoco")
}

apply(plugin = "io.github.gradle-nexus.publish-plugin")
apply(plugin = "kotlin")

repositories {
    google()
    maven {
        url = uri("https://central.sonatype.com/repository/maven-snapshots/")
        mavenContent { snapshotsOnly() }
    }
    mavenCentral()
}

nexusPublishing {
    repositories {
        create("ivyRepository") {
            publicationType.set(io.github.gradlenexus.publishplugin.NexusRepository.PublicationType.IVY)
        }
    }
}

apply(from = "ScatterRoutingService/scatterbrainSDK/scripts/publish-root.gradle")


gradle.startParameter.excludedTaskNames.addAll(
    gradle.startParameter.taskNames.filter {
        it.startsWith(":meshtastic-sdk:build-logic:")
    }
)