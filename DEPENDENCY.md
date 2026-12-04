# Using Artemis Core in another mod

For Forge 1.20.1 development, check out Artemis Core beside your mod and run this from the Artemis Core checkout with `JAVA_HOME` pointing to JDK 17.

```powershell
.\gradlew.bat publishMavenJavaPublicationToLocalDevelopmentRepository
```

On macOS or Linux, use `./gradlew` with the same task name. The task publishes the mod JAR, sources, and Maven metadata to the checkout's `repo/` directory.

Add the repository and dependency to your mod's existing `build.gradle` blocks. Adjust the repository path if the checkouts aren't siblings.

```groovy
repositories {
    maven {
        url = uri('../ArtemisCore/repo')
        content {
            includeModule 'de.artemis.artemiscore', 'artemiscore'
        }
    }
}

dependencies {
    implementation fg.deobf("de.artemis.artemiscore:artemiscore:0.1-forge-mc1.20.1")
}
```

Reload the consumer project in IntelliJ. ForgeGradle remaps the published jar to the consumer project's development mappings. Artemis Core supports Forge 47.x on Minecraft 1.20.1, so keep the Forge version your mod already targets. If you republish the same version, run the consumer's Gradle task with `--refresh-dependencies` to refresh a cached copy. When updating to a new version, update the dependency coordinate to match the published version.

If your mod requires Artemis Core, add this to its `META-INF/mods.toml`, replacing `your_mod_id` with its mod ID.

```toml
[[dependencies.your_mod_id]]
modId = "artemiscore"
mandatory = true
versionRange = "[0.1,)"
ordering = "NONE"
side = "BOTH"
```

The version range accepts Artemis Core `0.1` or newer. Players and servers install Artemis Core alongside your mod. On another machine or in CI, publish from a sibling checkout before building the consumer.
