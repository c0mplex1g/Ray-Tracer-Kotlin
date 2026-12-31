plugins {
    kotlin("jvm") version "2.0.0"
    application
}

group = "com.example"
version = "1.0.0"

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("MainKt")
}

repositories {
    mavenCentral()
}

sourceSets {
    main {
        kotlin {
            srcDirs("src")
        }
        resources {
            srcDirs("src")
        }
    }
}

dependencies {
    implementation(kotlin("stdlib"))
}

tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>("compileKotlin") {
    kotlinOptions {
        jvmTarget = "21"
        freeCompilerArgs = listOf("-Xjvm-default=all")
    }
}

tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>("compileTestKotlin") {
    kotlinOptions {
        jvmTarget = "21"
    }
}

tasks.register<JavaExec>("runGui") {
    group = "application"
    description = "Runs the scene builder GUI"
    mainClass.set("gui.SceneGui")
    classpath = project.sourceSets.named("main").get().runtimeClasspath
}
