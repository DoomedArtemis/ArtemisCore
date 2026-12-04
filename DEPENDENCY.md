# Using Artemis Core in another mod

For Minecraft 26.1.x development with NeoForge, check out Artemis Core beside your mod and run this from the Artemis Core checkout with `JAVA_HOME` pointing to JDK 25.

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
    implementation 'de.artemis.artemiscore:artemiscore:0.1-neoforge-mc26.1.x'
}
```

Reload the consumer project in IntelliJ. ModDevGradle picks up the mod from the runtime classpath. If you republish the same version, run the consumer's Gradle task with `--refresh-dependencies` to refresh a cached copy. When updating to a new version, update the dependency coordinate to match the published version.

If your mod requires Artemis Core, add this to its `META-INF/neoforge.mods.toml`, replacing `your_mod_id` with its mod ID.

```toml
[[dependencies.your_mod_id]]
modId = "artemiscore"
type = "required"
versionRange = "[0.1,)"
ordering = "NONE"
side = "BOTH"
```

The version range accepts Artemis Core `0.1` or newer. Players and servers install Artemis Core alongside your mod. On another machine or in CI, publish from a sibling checkout before building the consumer.


The default development target is Minecraft 26.1.2. Pass `-Pminecraft_version=26.1` or
`-Pminecraft_version=26.1.1` to build or run against that patch and select its matching NeoForge
and development dependencies. The artifact uses the `26.1.x` suffix for every development target. Pass
`-Pneo_version=<version>` to use another NeoForge build for that same Minecraft patch.
