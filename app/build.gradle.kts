plugins {
    id("com.android.application")
}

android {
    namespace = "com.cozyla.widgets"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cozyla.widgets"
        minSdk = 23
        targetSdk = 35
        versionCode = 38
        versionName = "0.12.12"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

val testRuntime = providers.environmentVariable("COZYLA_TEST_RUNTIME").orNull
if (testRuntime != null) {
    tasks.withType<Test>().configureEach {
        systemProperty("robolectric.dependency.dir", testRuntime)
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("org.robolectric:robolectric:4.16.1") {
        if (testRuntime != null) {
            exclude(group = "org.robolectric", module = "nativeruntime-dist-compat")
        }
    }
    if (testRuntime != null) {
        testRuntimeOnly(files("$testRuntime/nativeruntime-dist-compat-1.0.18.jar"))
    }
}

// This is one APK. A release must not leave any widget advertising the old version.
val widgetVersion = requireNotNull(android.defaultConfig.versionName)
val widgetCode = requireNotNull(android.defaultConfig.versionCode)
val readme = rootProject.file("README.md")
val catalog = rootProject.file("docs/widget-catalog.md")
val installGuide = rootProject.file("docs/versioning-and-install.md")

tasks.register("checkWidgetCatalog") {
    group = "verification"
    inputs.files(readme, catalog, installGuide)
    inputs.property("versionName", widgetVersion)
    inputs.property("versionCode", widgetCode)
    doLast {
        fun table(file: File, header: String, nameIndex: Int): List<String> {
            val rows = file.readLines().dropWhile { !it.startsWith(header) }.drop(2)
                .takeWhile { it.startsWith("|") }.map { row -> row.split('|').map { it.trim() } }
            check(rows.isNotEmpty() && rows.all { it.getOrNull(nameIndex + 1) == widgetVersion }) {
                "Update the widget versions in ${file.name} to $widgetVersion"
            }
            return rows.map { it[nameIndex] }.sorted()
        }
        check(table(readme, "| Widget |", 1) == table(catalog, "| ID |", 2)) {
            "README and widget catalog must list the same widgets"
        }
        val guide = installGuide.readText()
        check("`versionName = \"$widgetVersion\"`" in guide && "`versionCode = $widgetCode`" in guide) {
            "Update the current release in ${installGuide.name}"
        }
    }
}
