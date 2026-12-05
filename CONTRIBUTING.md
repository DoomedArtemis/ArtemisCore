<p align="center">
  <img src="https://raw.githubusercontent.com/DoomedArtemis/ArtemisCore/refs/heads/assets/Project%20Title.png" alt="Artemis Core" width="900">
</p>

<h1 align="center">Contributing to Artemis Core</h1>

Use the [GitHub issue forms](https://github.com/DoomedArtemis/ArtemisCore/issues/new/choose) to report bugs or suggest changes. For an issue in a downstream mod, include its name and version and the smallest example that reproduces the problem.

## Development setup

1. Fork and clone the repository. Base code and documentation changes on `1.20.1-fabric`. The `assets` branch hosts repository artwork.
2. Install JDK 21 for Gradle and JDK 17 for the Minecraft toolchain. If you use IntelliJ IDEA, open the repository as a Gradle project and set the Gradle JVM to JDK 21.
3. Run `./gradlew build` on macOS or Linux, or `.\gradlew.bat build` in PowerShell. The JAR is written to `build/libs/`.
4. Run `runClient` or `runServer` through the same wrapper for in-game testing.

## Example book

Launch the development client with `runClient`. In Creative mode, open the **Survival Field Guide** tab and take the book. You can also use `/give @s artemiscore_example:showcase` in a world with commands enabled. Its Java code and resources are under `src/exampleBook/`.

## Pull requests

Explain the change, link related issues, and describe how you verified it. For changes to guidebooks, model shapes, or cave generation, include the resource or dependent mod used for testing. Test generation changes in new chunks and dedicated server changes with `runServer` where applicable.

Call out changes that affect dependent mods, resource formats, or existing worlds. Keep generated build output, IDE metadata, and local run files out of the pull request.

Contributions are made under the repository's [MIT License](LICENSE). See the [Code of Conduct](CODE_OF_CONDUCT.md) for expectations in project spaces.
