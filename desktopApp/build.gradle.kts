import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.example.habittracker.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.example.habittracker"
            packageVersion = "1.0.0"

            // The installer ships a trimmed Java runtime; without java.sql the app crashes at launch.
            // List from `./gradlew :desktopApp:suggestRuntimeModules`.
            modules("java.instrument", "java.management", "java.prefs", "java.sql", "jdk.unsupported")

            windows {
                menu = true
                shortcut = true
                // Never change this: Windows uses it to replace an older install.
                upgradeUuid = "442A0CBD-1175-4A15-A405-4D78A5318742"
            }
        }
    }
}
