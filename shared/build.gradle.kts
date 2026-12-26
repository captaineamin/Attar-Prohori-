import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

val isMacOsHost = System.getProperty("os.name").lowercase().contains("mac")

kotlin {
    // Shared bytecode target consumed by Android (:app) and Desktop (Windows, macOS, Linux).
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    // Native iOS targets activate automatically when built on macOS / Xcode (or macOS CI).
    if (isMacOsHost) {
        listOf(
            iosArm64(),
            iosSimulatorArm64()
        ).forEach { target ->
            target.binaries.framework {
                baseName = "AttarProhoriShared"
                isStatic = true
            }
        }
    }

    sourceSets {
        val commonMain by getting
        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
            }
        }
        val jvmMain by getting
        val jvmTest by getting
    }
}
