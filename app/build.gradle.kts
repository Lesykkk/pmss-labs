plugins {
    id("com.google.gms.google-services")
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kover)
}

room {
    schemaDirectory("$projectDir/schemas")
}

android {
    namespace = "com.example.drivingstyleanalyzer"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.drivingstyleanalyzer"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    androidResources {
        noCompress += "tflite"
    }
}

kotlin {
    compilerOptions {
        // @Inject-constructor qualifiers apply to the parameter and the property alike.
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}

// Unit-test coverage of the logic (services, repositories, ViewModels, models).
// Composables, Android-only integrations and generated code are checked by previews and instrumented tests.
kover {
    reports {
        filters {
            excludes {
                annotatedBy(
                    "androidx.compose.runtime.Composable",
                    "androidx.compose.ui.tooling.preview.Preview",
                    "dagger.Module",
                    "javax.annotation.processing.Generated",
                    "dagger.internal.DaggerGenerated"
                )
                packages(
                    "com.example.drivingstyleanalyzer.di",
                    "com.example.drivingstyleanalyzer.integrations",
                    "com.example.drivingstyleanalyzer.ui.theme",
                    "hilt_aggregated_deps",
                    "dagger.hilt.internal.aggregatedroot.codegen"
                )
                classes(
                    "*_Factory", "*_Factory\$*", "*_HiltModules*", "*Hilt_*", "*_MembersInjector",
                    "*_GeneratedInjector", "*_ComponentTreeDeps", "*ComposableSingletons*",
                    "*.BuildConfig", "*.R", "*.R\$*",
                    "com.example.drivingstyleanalyzer.DrivingApp",
                    "com.example.drivingstyleanalyzer.ui.MainActivity",
                    "com.example.drivingstyleanalyzer.ui.common.PreviewSamples",
                    "com.example.drivingstyleanalyzer.ui.common.LocalSnackbarHostStateKt",
                    "com.example.drivingstyleanalyzer.ui.common.TimeFormatKt",
                    "com.example.drivingstyleanalyzer.ui.common.MessageTextKt"
                )
            }
        }
        verify {
            rule {
                minBound(80)
            }
        }
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-database")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.vico.compose.m3)
    implementation(libs.tensorflow.lite)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    debugImplementation(libs.leakcanary)
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.6.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.6.1")
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
