plugins {
    id("com.android.application")
}

// One version for the whole project: the VERSION file at the repository root.
val projectVersion = rootProject.file("../../VERSION").readText().trim()
val versionParts = projectVersion.split(".").map { it.toInt() }

android {
    namespace = "com.stratego.game"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.stratego.game"
        minSdk = 26
        targetSdk = 35
        versionCode = versionParts[0] * 10000 + versionParts[1] * 100 + versionParts[2]
        versionName = projectVersion
    }

    // Release signing comes from the environment (GitHub Actions secrets).
    // Without it, release builds are left unsigned.
    val releaseStoreFile = System.getenv("RELEASE_STORE_FILE")
    signingConfigs {
        if (!releaseStoreFile.isNullOrEmpty()) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // The web app is built from ../../web and bundled as an asset.
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/web-assets"))
}

// Builds the pages the app bundles (skip with -PskipWebBuild to reuse existing builds):
//   index.html     single-player game               (single/web/dist)
//   client.html    multiplayer client other devices load from the host phone  (server/public)
//   lan-host.html  the host page: game server + client, runs in the app's WebView (server/dist-android)
val buildPages by tasks.registering(Exec::class) {
    workingDir = rootProject.file("..")
    commandLine("sh", "-c", "(cd web && npm run build) && (cd ../server && npm run build && npm run build:android)")
    onlyIf { !project.hasProperty("skipWebBuild") }
}

val copyPages by tasks.registering(Copy::class) {
    dependsOn(buildPages)
    from(rootProject.file("../web/dist/index.html"))
    from(rootProject.file("../../server/dist-android/lan-host.html"))
    from(rootProject.file("../../server/public/index.html")) { rename { "client.html" } }
    into(layout.buildDirectory.dir("generated/web-assets"))
}

tasks.named("preBuild") { dependsOn(copyPages) }

dependencies {
    testImplementation("junit:junit:4.13.2")
}
