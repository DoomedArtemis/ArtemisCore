# Using Artemis Core in another mod

For Fabric 1.21.11 development, check out Artemis Core beside your mod and run this from the Artemis Core checkout with `JAVA_HOME` pointing to JDK 21.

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
    modImplementation 'de.artemis.artemiscore:artemiscore:0.1-fabric-mc1.21.11'
}
```

Reload the consumer project in IntelliJ. Fabric Loom remaps the published mod to your development mappings and loads it at runtime. If you republish the same version, run the consumer's Gradle task with `--refresh-dependencies` to refresh a cached copy. When updating to a new version, update the dependency coordinate to match the published version.

If your mod requires Artemis Core, add `"artemiscore": ">=0.1"` to the `depends` object in your `fabric.mod.json`.

The version range accepts Artemis Core `0.1` or newer. Players and servers install Artemis Core and Fabric API alongside your mod. On another machine or in CI, publish from a sibling checkout before building the consumer.
