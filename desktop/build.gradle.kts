plugins {
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    kotlin("jvm")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.runtime)
}

compose.desktop {
    application {
        mainClass = "com.maheshtechnicals.sealplus.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Msi)
            packageName = "SealPlus"
            packageVersion = currentVersion.name
            description = "Seal Plus cross-platform video downloader"
            vendor = "Mahesh Technicals"
        }
    }
}
