plugins {
    java
    application
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
    options.encoding = "UTF-8"
}

application {
    mainClass.set("org.airtribe.library.Main")
}

// Tests are plain Java (no external dependencies), so they run as a JavaExec task.
val libraryTest = tasks.register<JavaExec>("libraryTest") {
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("org.airtribe.library.LibraryTest")
}
tasks.test { enabled = false }
tasks.check { dependsOn(libraryTest) }
