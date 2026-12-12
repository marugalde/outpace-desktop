# Build

Use JDK 21.

```bash
./gradlew test
./gradlew run
./gradlew package
```

Native distribution tasks include MSI/EXE, DMG, DEB and AppImage targets. A host can package
only formats supported by the installed JDK and Compose toolchain.

Installer metadata uses a numeric version with its major component offset by one, because
`jpackage` rejects major version zero. The application About screen, artifact filenames, tags and
release notes retain the semantic version unchanged.

The current Linux ARM64 host also verified `packageUberJarForCurrentOS`, producing
`build/compose/jars/Outpace-linux-arm64-1.0.0.jar`.
