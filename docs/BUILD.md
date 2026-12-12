# Build

Use JDK 21.

```bash
./gradlew test
./gradlew run
./gradlew package
```

Native distribution tasks include MSI/EXE, DMG, DEB and AppImage targets. A host can package
only formats supported by the installed JDK and Compose toolchain.

The current Linux ARM64 host also verified `packageUberJarForCurrentOS`, producing
`build/compose/jars/Outpace-linux-arm64-1.0.0.jar`.
