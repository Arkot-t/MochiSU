@file:Suppress("UnstableApiUsage")

import com.android.build.gradle.internal.api.BaseVariantOutputImpl
import com.android.build.gradle.tasks.PackageAndroidArtifact

plugins {
    alias(libs.plugins.agp.app)
    alias(libs.plugins.kotlin)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.lsplugin.apksign)
    id("kotlin-parcelize")
}

val managerVersionCode: Int by rootProject.extra
val managerVersionName: String by rootProject.extra

// The manager signing certificate the kernel trusts lives in kernel/Kbuild
// (KSU_NEXT_MANAGER_SIZE / KSU_NEXT_MANAGER_HASH). Read it from there so the
// app and the kernel can never disagree about the "official" BakaSU signature.
val kbuildFile = rootProject.file("../kernel/Kbuild")
val expectedSignatureHash: String = (project.findProperty("KSU_NEXT_MANAGER_HASH") as String?)
    ?: Regex("""KSU_NEXT_MANAGER_HASH\s*:=\s*([0-9a-fA-F]{64})""")
        .find(kbuildFile.takeIf { it.exists() }?.readText().orEmpty())
        ?.groupValues?.get(1)?.lowercase()
    ?: ""

// The GitHub repository the project lives in: the app links to it as its source code, and its releases feed the in-app
// updater. Override with -PMOCHISU_REPO=owner/repo when you publish a fork; pass -PBAKASU_UPDATE_REPO= (empty) to turn the updater off.
val sourceRepo: String = (project.findProperty("MOCHISU_REPO") as String?) ?: "Arkot-t/MochiSU"
val updateRepo: String = (project.findProperty("BAKASU_UPDATE_REPO") as String?) ?: sourceRepo

apksign {
    storeFileProperty = "KEYSTORE_FILE"
    storePasswordProperty = "KEYSTORE_PASSWORD"
    keyAliasProperty = "KEY_ALIAS"
    keyPasswordProperty = "KEY_PASSWORD"
}

android {
    namespace = "io.github.cat323.bakasu"

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    defaultConfig {
        buildConfigField("String", "EXPECTED_SIGNATURE_SHA256", "\"$expectedSignatureHash\"")
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
        buildConfigField("String", "SOURCE_URL", "\"https://github.com/$sourceRepo\"")
    }

    // Three apps from one codebase: MochiSU (any phone), MochiSU Hoshi (Samsung edition) and MochiSU Kitsune (SuSFS). Same signing key,
    // so the kernel recognises both; different id, name, icon and update asset prefix, so they never mix.
    // The spoof script writes MOCHISU_SPOOF_ID into gradle.properties to randomise the id of the spoofed build.
    flavorDimensions += "edition"
    productFlavors {
        val spoofId = project.findProperty("MOCHISU_SPOOF_ID") as String?
        create("mochi") {
            dimension = "edition"
            applicationId = spoofId ?: "app.mochisu"
            buildConfigField("String", "EDITION", "\"mochi\"")
            resValue("string", "app_package", applicationId!!)
        }
        create("hoshi") {
            dimension = "edition"
            applicationId = spoofId ?: "app.mochisu.hoshi"
            buildConfigField("String", "EDITION", "\"hoshi\"")
            resValue("string", "app_package", applicationId!!)
        }
        create("kitsune") {
            dimension = "edition"
            applicationId = spoofId ?: "app.mochisu.kitsune"
            buildConfigField("String", "EDITION", "\"kitsune\"")
            resValue("string", "app_package", applicationId!!)
        }
    }

    buildFeatures {
        aidl = true
        buildConfig = true
        compose = true
        prefab = true
    }

    kotlinOptions {
        jvmTarget = "21"
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            // https://stackoverflow.com/a/58956288
            // It will break Layout Inspector, but it's unused for release build.
            excludes += "META-INF/*.version"
            // https://github.com/Kotlin/kotlinx.coroutines?tab=readme-ov-file#avoiding-including-the-debug-infrastructure-in-the-resulting-apk
            excludes += "DebugProbesKt.bin"
            // https://issueantenna.com/repo/kotlin/kotlinx.coroutines/issues/3158
            excludes += "kotlin-tooling-metadata.json"
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    applicationVariants.all {
        outputs.forEach {
            val output = it as BaseVariantOutputImpl
            val prefix = when (flavorName) {
                "hoshi" -> "MochiSU_Hoshi"
                "kitsune" -> "MochiSU_Kitsune"
                else -> "MochiSU"
            }
            output.outputFileName = "${prefix}_${managerVersionName}_${managerVersionCode}-${buildType.name}.apk"
        }
        kotlin.sourceSets {
            getByName(name) {
                kotlin.srcDir("build/generated/ksp/$name/kotlin")
            }
        }
    }

    // https://stackoverflow.com/a/77745844
    tasks.withType<PackageAndroidArtifact> {
        doFirst { appMetadata.asFile.orNull?.writeText("") }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    bundle {
        language {
            enableSplit = false
        }
    }

}

ksp {
    arg("compose-destinations.defaultTransitions", "none")
}

tasks.register<Copy>("mergeScripts") {
    into("${project.projectDir}/src/main/resources/META-INF/com/google/android")
    from(rootProject.file("scripts/update_binary.sh")) {
        rename { "update-binary" }
    }
    from(rootProject.file("scripts/updater_script.sh")) {
        rename { "updater-script" }
    }
}

tasks.named("preBuild") {
    dependsOn("mergeScripts")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.compose.destinations.core)
    ksp(libs.compose.destinations.ksp)

    implementation(libs.com.github.topjohnwu.libsu.core)
    implementation(libs.com.github.topjohnwu.libsu.service)
    implementation(libs.com.github.topjohnwu.libsu.io)

    implementation(libs.dev.rikka.rikkax.parcelablelist)

    implementation(libs.io.coil.kt.coil.compose)

    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.me.zhanghai.android.appiconloader.coil)

    implementation(libs.sheet.compose.dialogs.core)
    implementation(libs.sheet.compose.dialogs.list)
    implementation(libs.sheet.compose.dialogs.input)

    implementation(libs.markdown)
    implementation(libs.androidx.webkit)

    implementation(libs.lsposed.cxx)

    implementation(libs.mmrl.ui)
    implementation("androidx.biometric:biometric:1.2.0-alpha05")
}