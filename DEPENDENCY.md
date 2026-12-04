# Using Artemis Core in another mod

For Fabric 26.1.x development, check out Artemis Core beside your mod and run this from the Artemis Core checkout with `JAVA_HOME` pointing to JDK 25.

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
    implementation 'de.artemis.artemiscore:artemiscore:0.1-fabric-mc26.1.x'
}
```

Reload the consumer project in IntelliJ. Fabric Loom loads the published mod from your development runtime classpath. If you republish the same version, run the consumer's Gradle task with `--refresh-dependencies` to refresh a cached copy. When updating to a new version, update the dependency coordinate to match the published version.

If your mod requires Artemis Core, add `"artemiscore": ">=0.1"` to the `depends` object in your `fabric.mod.json`.

The version range accepts Artemis Core `0.1` or newer. Players and servers install Artemis Core and Fabric API alongside your mod. On another machine or in CI, publish from a sibling checkout before building the consumer.

The same artifact supports Minecraft 26.1, 26.1.1, and 26.1.2. The default development target is 26.1.2. Pass `-Pminecraft_version=26.1` or `-Pminecraft_version=26.1.1` to build or launch against an earlier patch with its matching Fabric API version.
