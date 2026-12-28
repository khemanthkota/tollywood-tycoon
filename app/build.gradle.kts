plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val playVersionCode = providers.gradleProperty("playVersionCode").orNull?.let { value ->
    requireNotNull(value.toIntOrNull()?.takeIf { it in 18..2_100_000_000 }) {
        "playVersionCode must be an integer between 18 and 2100000000."
    }
}
val sideBySideDebug = providers.gradleProperty("sideBySideDebug").map(String::toBoolean).getOrElse(false)

// Online play connects here. Without it the app says online play is not ready yet.
val onlinePartyOrigin = providers.gradleProperty("onlinePartyOrigin").orNull.orEmpty().trim().trimEnd('/').also { value ->
    require(value.isEmpty() || value.matches(Regex("https://[a-z0-9.-]+"))) {
        "onlinePartyOrigin must look like https://name.workers.dev, without a page name."
    }
}

val filamentPhysicalQa = providers.gradleProperty("filamentPhysicalQa").map(String::toBoolean).getOrElse(false)

// Category roots are Android resource directories, merged without changing R IDs.
val artworkResourceRoots = listOf(
    "characters/actors",
    "characters/actresses",
    "characters/directors",
    "buildings",
    "film-sets/stage-art",
    "film-sets/designs",
    "cameras",
    "equipment",
    "posters",
    "themes/default",
    "audio",
    "animations",
    "theaters"
)

android {
    sourceSets.getByName("main").res.srcDirs(*artworkResourceRoots.map { "src/main/artwork/$it/res" }.toTypedArray())
    namespace = "com.khemanthkota.tollywoodtycoon"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        manifestPlaceholders["launcherLabel"] = "@string/app_name"
        applicationId = "com.cinematycoonbid.game"
        minSdk = 24
        // Keep LAN parties working on Android 17 while meeting Play's API 36 update requirement.
        targetSdk = 36
        versionCode = playVersionCode ?: 18
        versionName = "1.3.0"
        resValue("string", "online_party_origin", onlinePartyOrigin)

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            if (filamentPhysicalQa) {
                applicationIdSuffix = ".filamentqa"
                manifestPlaceholders["launcherLabel"] = "Cinema Empire Filament QA"
            } else if (sideBySideDebug) {
                applicationIdSuffix = ".qa"
            }
        }
        release {
            // Keep off. Partial R8 (packageScope) split Kotlin's package-private classes and 1.2.3 crashed on phones with
            // IllegalAccessError. Turn on again only when tools/release_smoke_test.sh passes on the optimized build.
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        resValues = true
    }
}

dependencies {
    implementation(project(":engines:empire-finance"))
    implementation(project(":engines:empire-production"))
    implementation(project(":engines:empire-assets"))
    implementation(project(":engines:empire-distribution"))
    implementation(project(":engines:empire-talent"))
    implementation(project(":engines:empire-crafts"))
    implementation(project(":engines:empire-story"))
    implementation(project(":engines:empire-sourcing"))
    implementation(project(":engines:empire-market"))
    implementation(project(":engines:empire-studio"))
    implementation(project(":engines:empire-film"))
    implementation(project(":engines:auction"))
    implementation(project(":engines:codewords"))
    implementation(project(":engines:trivia"))
    implementation("com.google.android.gms:play-services-cast-framework:22.0.0")
    // Cast pulls in an older Fragment; Activity Result permission callbacks require >= 1.3.0.
    implementation("androidx.fragment:fragment:1.6.2")
    implementation("com.google.android.filament:filament-utils-android:1.56.0")
    implementation("org.java-websocket:Java-WebSocket:1.5.7")
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("com.google.zxing:core:3.5.3")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation("org.json:json:20250517")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
// Keep packaged Empire images under the empire_ prefix in resources or assets.
val checkEmpireImageBudget = tasks.register("checkEmpireImageBudget") {
    group = "verification"
    description = "Checks the total size of bundled Empire image assets."
    inputs.files(fileTree("src") {
        include("**/res/**/empire_*", "**/assets/**/empire_*", "**/assets/empire/**")
        exclude("androidTest/**", "test/**")
    })
    doLast {
        val limit = 5_000_000L
        val bytes = inputs.files.sumOf { it.length() }
        check(bytes <= limit) { "Bundled Empire assets total ${bytes} bytes (limit: ${limit} bytes)." }
        logger.lifecycle("Bundled Empire assets: ${bytes} of ${limit} bytes.")
    }
}

tasks.named("preBuild").configure { dependsOn(checkEmpireImageBudget) }
