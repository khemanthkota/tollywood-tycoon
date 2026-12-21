plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(project(":engines:empire-assets"))
    implementation(project(":engines:empire-finance"))
    implementation(project(":engines:empire-market"))
    implementation(project(":engines:empire-talent"))
    // Android supplies org.json at runtime; do not package a second implementation.
    compileOnly("org.json:json:20250517")
    testImplementation("org.json:json:20250517")
    testImplementation(libs.junit)
}
