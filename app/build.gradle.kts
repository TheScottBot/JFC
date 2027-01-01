import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
}

/** Turns the theme file into Android colours and sizes, so none is ever typed in by hand. */
@CacheableTask
abstract class GenerateThemeResources : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val themeFile: RegularFileProperty

    @get:OutputDirectory
    abstract val resourceDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val theme = JsonSlurper().parse(themeFile.get().asFile) as Map<*, *>
        val tokens = theme["tokens"] as Map<*, *>
        val colour = Regex("#[0-9a-f]{6}")
        val colourLines = tokens.filterValues { value -> value is String && colour.matches(value) }
            .map { (name, value) -> """    <color name="$name">$value</color>""" }
        // The other sizes describe tfii's panel. These three are what the two share.
        val sizeLines = listOf("corner_radius", "outline_width", "divider_width")
            .map { name -> """    <dimen name="$name">${checkNotNull(tokens[name])}dp</dimen>""" }
        val valuesDirectory = resourceDirectory.get().dir("values").asFile.apply { mkdirs() }
        valuesDirectory.resolve("thyme.xml").writeText(
            (listOf("<resources>") + colourLines + sizeLines + "</resources>").joinToString("\n", postfix = "\n"),
        )
    }
}

val generateThemeResources = tasks.register<GenerateThemeResources>("generateThemeResources") {
    themeFile.set(layout.projectDirectory.file("theme/thyme.json"))
}

androidComponents.onVariants { variant ->
    variant.sources.res?.addGeneratedSourceDirectory(generateThemeResources, GenerateThemeResources::resourceDirectory)
}

android {
    namespace = "fyi.punkdev.jfc"
    compileSdk = 37

    defaultConfig {
        applicationId = "fyi.punkdev.jfc"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    // Google Play's encrypted dependency list, which F-Droid does not accept.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        // These compare against whatever was published today, so the same commit could pass then fail.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
        // The icon keeps its own colours rather than taking the wallpaper's.
        disable += "MonochromeLauncherIcon"
    }

    testOptions {
        unitTests.all { testTask -> testTask.useJUnitPlatform() }
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    implementation(project(":cleaning"))
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
