import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.maven.publish)
}
kotlin {
    val osName = System.getProperty("os.name").lowercase()
    val hostOs = when {
        osName.startsWith("windows") -> "windows"
        osName.startsWith("mac") || osName == "darwin" -> "macos"
        osName == "linux" -> "linux"
        else -> "desktop"
    }

    jvm(hostOs)

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(libs.compose.runtime)
                implementation(libs.compose.ui)
                implementation(libs.compose.foundation)
                implementation(libs.jctools.core)
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
            }
        }

        // Linux uses only the shared API and its no-op actuals, without desktop runtime patches.
        if (hostOs == "linux") {
            commonMain.resources.exclude("META-INF/native-image/**")
            return@sourceSets
        }

        val desktopMain = maybeCreate("desktopMain").apply {
            dependsOn(commonMain)
        }
        val desktopTest = maybeCreate("desktopTest").apply {
            dependsOn(commonTest)
        }
        if (hostOs != "desktop") {
            getByName("${hostOs}Main").dependsOn(desktopMain)
            getByName("${hostOs}Test").dependsOn(desktopTest)
        }
        if (hostOs == "windows") {
            val windowsMain by getting {
                dependencies {
                    implementation("org.jetbrains.skiko:skiko-awt-runtime-windows-x64:0.9.37.4")
                }
            }
        }
        if (hostOs == "macos") {
            val macosMain by getting {
                dependencies {
                    implementation("org.jetbrains.skiko:skiko-awt-runtime-macos-x64:0.9.37.4")
                    implementation("org.jetbrains.skiko:skiko-awt-runtime-macos-arm64:0.9.37.4")
                }
            }
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

tasks.withType<JavaCompile>().configureEach {
    sourceCompatibility = "17"
    targetCompatibility = "17"
}
