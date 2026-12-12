import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    // Turns @Composable functions into real UI code. (No kotlin-android plugin: AGP 9 compiles Kotlin by itself.)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropsFile = rootProject.file("release.properties")
val keystoreProps = Properties()

if (keystorePropsFile.exists()) {
    keystoreProps.load(FileInputStream(keystorePropsFile))
}

val hasValidSigningProps = keystorePropsFile.exists().also { exists ->
    if (exists) {
        FileInputStream(keystorePropsFile).use { keystoreProps.load(it) }
    }
}.let {
    listOf("storeFile", "storePassword",
            "keyAlias", "keyPassword").all { key ->
        keystoreProps[key] != null
    }
}

// Every resource root must hold Android type folders (drawable, mipmap, values, font, ...) directly inside it.
// Config and Fonts are one root each; every folder inside Icons and Images is its own root (Icons/launcher/mipmap-hdpi/...).
val topFoldersWhoseSubfoldersAreEachOneResourceRoot = listOf("Icons", "Images")
val everyFolderThatIsOneResourceRoot = listOf("Config", "Fonts") +
        topFoldersWhoseSubfoldersAreEachOneResourceRoot.flatMap { topFolderName ->
            (file(topFolderName).listFiles() ?: emptyArray())
                .filter { childOfTheTopFolder -> childOfTheTopFolder.isDirectory }
                .sortedBy { childOfTheTopFolder -> childOfTheTopFolder.name }
                .map { childOfTheTopFolder -> "$topFolderName/${childOfTheTopFolder.name}" }
        }

android {
    // The same name as the Java version of the app, and the name every Kotlin file starts with ("package ..."). The app id below
    // cannot be changed once the app is on Google Play, so it is set to its final value now.
    namespace = "io.github.cfoxy1.verselet"
    compileSdk = 36

    // disable linter
    lint {
        checkReleaseBuilds = false
    }

    sourceSets {
        getByName("main") {
            manifest.srcFile("AndroidManifest.xml")

            // The Kotlin files can sit in any folders under Kotlin/. The package of every file is still io.github.cfoxy1.verselet:
            // the folders do not have to match the package. (If the Compose preview of Code On The Go stops finding the files, move
            // the folder Kotlin to src/main/kotlin and delete this one line.)
            kotlin.directories.add("Kotlin")

            res.directories.addAll(everyFolderThatIsOneResourceRoot)
        }
    }

    signingConfigs {
        if (hasValidSigningProps) {
            create("release") {
                storeFile = rootProject.file(keystoreProps["storeFile"] as String)
                storePassword = keystoreProps["storePassword"] as String
                keyAlias = keystoreProps["keyAlias"] as String
                keyPassword = keystoreProps["keyPassword"] as String
            }
        }
    }

    defaultConfig {
        applicationId = "io.github.cfoxy1.verselet"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        debug {
            // Lets this Kotlin version be installed next to the Java version of the app while both are being tested (the debug app
            // gets the id io.github.cfoxy1.verselet.kotlin, so it has its own settings and its own widget).
            // Delete this line to make the debug build replace the Java version instead. The release build always has the plain id.
            applicationIdSuffix = ".kotlin"
        }
        release {
            if (hasValidSigningProps) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        // Needed for Compose. (viewBinding is gone: the only XML screen was replaced by Compose.)
        compose = true
    }
    packaging {
        resources {
            resources.excludes.add("/META-INF/{AL2.0,LGPL2.1}")
            resources.excludes.add("META-INF/kotlinx_coroutines_core.version")

            // The part below is only needed for compose builds.
            // This packaging block is required to solve interdependency conflicts.
            // They arise only when using local maven repo, so I suppose online repos have some way of solving such issues.

            // Caused by: com.android.builder.merge.DuplicateRelativeFileException: 4 files found with path 'commonMain/default/linkdata/module' from inputs:
            // - AndroidIDE\libs_source\gradle\localMvnRepository\androidx\collection\collection\1.4.2\collection-1.4.2.jar
            // - AndroidIDE\libs_source\gradle\localMvnRepository\androidx\lifecycle\lifecycle-common\2.8.7\lifecycle-common-2.8.7.jar
            // - AndroidIDE\libs_source\gradle\localMvnRepository\androidx\annotation\annotation\1.8.1\annotation-1.8.1.jar
            // - AndroidIDE\libs_source\gradle\localMvnRepository\org\jetbrains\kotlinx\kotlinx-coroutines-core\1.7.3\kotlinx-coroutines-core-1.7.3.jar
            // And some others.
            resources.pickFirsts.add("nonJvmMain/default/linkdata/package_androidx/0_androidx.knm")
            resources.pickFirsts.add("nonJvmMain/default/linkdata/root_package/0_.knm")
            resources.pickFirsts.add("nonJvmMain/default/linkdata/module")

            resources.pickFirsts.add("nativeMain/default/linkdata/root_package/0_.knm")
            resources.pickFirsts.add("nativeMain/default/linkdata/module")

            resources.pickFirsts.add("commonMain/default/linkdata/root_package/0_.knm")
            resources.pickFirsts.add("commonMain/default/linkdata/module")
            resources.pickFirsts.add("commonMain/default/linkdata/package_androidx/0_androidx.knm")

            resources.pickFirsts.add("META-INF/kotlin-project-structure-metadata.json")

            resources.merges.add("commonMain/default/manifest")
            resources.merges.add("nonJvmMain/default/manifest")
            resources.merges.add("nativeMain/default/manifest")
        }
    }

    configurations.all {
        resolutionStrategy {
            // Keep the Kotlin standard library on the same version as the Kotlin compiler.
            force("org.jetbrains.kotlin:kotlin-stdlib:2.3.21")
            force("org.jetbrains.kotlin:kotlin-stdlib-jdk7:2.3.21")
            force("org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.3.21")

            // REMOVED: the old force(...) lines for androidx.collection 1.4.2, androidx.annotation 1.8.1,
            // androidx.core:core-ktx 1.8.0, androidx.lifecycle:lifecycle-runtime-ktx 2.3.1 and
            // androidx.collection:collection-ktx 1.4.2. Compose 1.11 needs newer versions of all of those,
            // and forcing the old ones would make the build fail or crash at runtime.
        }
    }
}

dependencies {
    // The BOM picks matching versions for every Compose library, so the Compose lines below need no version.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    // Only for @Preview (the preview pane in Code On The Go / Android Studio).
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.appcompat)
    implementation(libs.android.material)
    implementation(libs.androidx.startup.runtime)
    implementation(libs.androidx.interpolator)
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation("androidx.work:work-runtime:2.12.0")
}