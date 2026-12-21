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
    implementation(project(":engines:empire-studio"))
    implementation(project(":engines:empire-distribution"))
    implementation(project(":engines:empire-finance"))
    implementation(project(":engines:empire-market"))
    implementation(project(":engines:empire-talent"))
    testImplementation(libs.junit)
}
