# Build

Use JDK 21.

```bash
./gradlew test
./gradlew run
./gradlew package
```

Native distribution tasks include MSI/EXE, DMG, DEB and AppImage targets. A host can package
only formats supported by the installed JDK and Compose toolchain.

Native package metadata uses the semantic version unchanged, except that `jpackage` requires a
positive major component, so zero-major releases are offset by one for packaging only. The app's
About screen, artifact filenames, release tags and release notes retain the exact semantic version.

The current Linux ARM64 host also verified `packageUberJarForCurrentOS`, producing
`build/compose/jars/Outpace-linux-arm64-1.0.0.jar`.

## Windows MSI

The release workflow uses the Compose `packageMsi` task with a fixed upgrade UUID and per-user
installation:

```bash
./gradlew packageMsi -PreleaseVersion=0.1.0
```

Keep `windowsUpgradeUuid` in `build.gradle.kts` stable between releases so Windows Installer can
recognize and upgrade an existing Outpace installation. Per-user installation avoids the UAC
elevation prompt. Existing per-machine installations may need a one-time manual uninstall because
Windows Installer does not upgrade across install scopes.

### Code signing

Unsigned installers can trigger SmartScreen or Defender reputation warnings even though the MSI
does not request elevation. The release workflow signs the MSI when these repository secrets are
configured:

- `WINDOWS_CERTIFICATE`: base64-encoded PFX certificate
- `WINDOWS_CERTIFICATE_PASSWORD`: PFX password

Without the secrets the workflow still produces a working unsigned MSI.
