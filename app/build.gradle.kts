plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val validateProductionArt = providers.gradleProperty("orihon.validateProductionArt")
    .map { it.toBooleanStrict() }.orElse(false)
val candidateArtDir = providers.gradleProperty("orihon.candidateArtDir")
val candidateClockFolds = providers.gradleProperty("orihon.candidateClockFolds").orElse("")
require(!validateProductionArt.get() || !candidateArtDir.isPresent) {
    "The candidate clock sweep and production clock sweep require separate runs."
}

val encryptArt = providers.gradleProperty("orihon.encryptArt").map { it.toBooleanStrict() }.orElse(false)
val artKey = if (encryptArt.get()) providers.environmentVariable("ORIHON_DARK_ART_KEY").orNull else null
require(!encryptArt.get() || (artKey != null && artKey.matches(Regex("[0-9a-fA-F]{64}")))) {
    "ORIHON_DARK_ART_KEY must contain exactly 64 hexadecimal characters when art encryption is enabled."
}

// Publisher-owned upload key; credentials are supplied only through the environment.
val signingNames = listOf("ORIHON_DARK_KEYSTORE", "ORIHON_DARK_KEYSTORE_PASSWORD", "ORIHON_DARK_KEY_ALIAS", "ORIHON_DARK_KEY_PASSWORD")
val signingValues = signingNames.map { providers.environmentVariable(it).orNull }
require(signingValues.all { it.isNullOrBlank() } || signingValues.all { !it.isNullOrBlank() }) {
    "Set all four ORIHON_DARK signing environment variables or leave all unset."
}

android {
    namespace = "com.orihon.app"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    buildToolsVersion = "36.0.0"
    assetPacks += listOf(":assetpacks:edition2028")
    defaultConfig {
        applicationId = "com.orihon.dark"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "PAPER_VARIANT", "\"dark\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "ART_KEY", "\"${artKey.orEmpty()}\"")
    }
    if (signingValues.all { !it.isNullOrBlank() }) {
        signingConfigs.create("publisher") {
            storeFile = rootProject.file(signingValues[0]!!)
            storePassword = signingValues[1]
            keyAlias = signingValues[2]
            keyPassword = signingValues[3]
        }
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-preview"
            buildConfigField("boolean", "REFERENCE_CONTENT", "true")
        }
        release {
            signingConfig = signingConfigs.findByName("publisher")
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("boolean", "REFERENCE_CONTENT", "false")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    sourceSets {
        getByName("debug").assets.directories.add(rootProject.file(
            if (validateProductionArt.get()) "content/production" else "content/reference").path)
        getByName("main").assets.directories.add(layout.buildDirectory.dir("generated/catalogueAssets").get().asFile.path)
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    lint { abortOnError = true; checkReleaseBuilds = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

tasks.withType<Test>().configureEach {
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    systemProperty("orihon.validateProductionArt", validateProductionArt.get())
    systemProperty("orihon.projectRoot", rootProject.projectDir.absolutePath)
    systemProperty("orihon.candidateClockFolds", candidateClockFolds.get())
    candidateArtDir.orNull?.let { path ->
        val candidateDirectory = rootProject.file(path)
        systemProperty("orihon.candidateArtDir", candidateDirectory.absolutePath)
        inputs.dir(candidateDirectory)
    }
    maxHeapSize = "1024m"
    if (name == "testDebugUnitTest") {
        val scope = when {
            candidateArtDir.isPresent -> "candidate"
            validateProductionArt.get() -> "production"
            else -> "reference"
        }
        outputs.file(rootProject.layout.buildDirectory.file("reports/clock/$scope-clock.json"))
        inputs.files(rootProject.file("core/src/main/kotlin/com/orihon/core/Clock.kt"),
            file("src/main/java/com/orihon/app/platform/WallpaperRenderer.kt"),
            file("src/main/java/com/orihon/app/platform/SubjectArt.kt"),
            file("src/main/java/com/orihon/app/platform/WallpaperScene.kt"),
            file("src/main/res/drawable-nodpi/paper_grain.png"))
    }
}

val prepareCatalogue = tasks.register<Copy>("prepareCatalogue") {
    from(rootProject.file("content/catalogue.json"))
    into(layout.buildDirectory.dir("generated/catalogueAssets"))
}
tasks.named("preBuild").configure { dependsOn(prepareCatalogue) }

// Production packaging cannot accidentally contain the design reference or incomplete calendar.
val verifyReleaseContent = tasks.register<Exec>("verifyReleaseContent") {
    workingDir(rootProject.projectDir)
    commandLine("python3", "tools/content/validate_content.py", "--release", "--from-date",
        providers.gradleProperty("orihon.releaseWindowStart").orElse("2028-01-01").get(),
        "--days", "90", "--report", "build/reports/content-release.json")
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(verifyReleaseContent) }

val verifyReleaseClock = tasks.register<Exec>("verifyReleaseClock") {
    dependsOn(verifyReleaseContent)
    workingDir(rootProject.projectDir)
    commandLine("python3", "tools/platform/verify_clock_report.py")
}
val verifyReleaseLocales = tasks.register<Exec>("verifyReleaseLocales") {
    workingDir(rootProject.projectDir)
    commandLine("python3", "tools/i18n/validate.py", "--release")
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(verifyReleaseClock, verifyReleaseLocales) }

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":core"))
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.11.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
