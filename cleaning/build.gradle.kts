import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin. Android is not on the class path, so the compiler refuses any use of it.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
        // Refuses Java newer than 11, which older Android versions may lack.
        freeCompilerArgs.add("-Xjdk-release=11")
        allWarningsAsErrors.set(true)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

// Only the tests use Java 17, which JUnit 6 needs.
listOf(configurations.testCompileClasspath, configurations.testRuntimeClasspath).forEach { testClasspath ->
    testClasspath.configure {
        attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 17)
    }
}

tasks.compileTestJava {
    sourceCompatibility = "17"
    targetCompatibility = "17"
}

tasks.compileTestKotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.set(listOf("-Xjdk-release=17"))
    }
}

tasks.test {
    useJUnitPlatform()
}

dependencies {
    // Without the four older libraries it brings. Only its XML rules need them, and no class used here touches those.
    implementation(libs.commons.validator) { isTransitive = false }
    implementation(libs.libphonenumber)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
