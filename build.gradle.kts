plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
}

providers.gradleProperty("miBuildDir").orNull?.let { root ->
    subprojects {
        layout.buildDirectory.set(file("$root/$name"))
    }
}
