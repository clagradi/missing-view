plugins {
    id("org.jetbrains.kotlin.jvm")
    application
}
kotlin { jvmToolchain(17) }
application { mainClass.set("dev.clagradi.missingview.geometry.ExportFixturesKt") }
dependencies { testImplementation(kotlin("test")) }
tasks.test { useJUnitPlatform() }
