plugins {
    id("rainbow.base-conventions")
    id("rainbow.publish-conventions")
}

loom {
    accessWidenerPath = file("src/main/resources/rainbow.classtweaker")

    runs.clear()
}

tasks.withType<Jar> {
    archiveAppendix = "core"
}
