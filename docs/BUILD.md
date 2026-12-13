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

## Windows MSI

The release workflow builds the MSI with a fixed upgrade UUID and per-user installation:

```powershell
./gradlew createDistributable
./gradlew packageMsiWithUpdateSupport -PreleaseVersion=0.1.0
```

`packageMsiWithUpdateSupport` runs `jpackage` directly so it can use
`packaging/windows/main.wxs`. That WiX source adds a type 34 custom action that runs
`taskkill.exe /F /T /IM Outpace.exe` before `RemoveExistingProducts`. The removal is scheduled
after `InstallInitialize` so MSI has initialized its directory manager before the custom action
resolves `TARGETDIR`. Windows matches image names case-insensitively, so this terminates both the
desktop app and the `outpace.exe` engine when an update starts. The engine lives in the user's
application data directory, so it is not part of the MSI itself. The WiX Util extension's
`CloseApplication` action cannot be used here because WiX 3 does not provide it for x64 packages.
The installer also prompts for shortcut creation and shows the normal completion dialog when
installation succeeds.

The task requires WiX 3. The Compose Gradle plugin downloads it automatically as `unzipWix`; if
WiX is already installed set `WIX_PATH` to its directory. Keep `windowsUpgradeUuid` in
`build.gradle.kts` stable between releases; changing it makes Windows treat the next MSI as an
unrelated product.

Per-user installation avoids the UAC elevation prompt. Existing per-machine installations may
need a one-time manual uninstall because Windows Installer does not upgrade across install scopes.

### Code signing

Unsigned installers can trigger SmartScreen or Defender reputation warnings even though the MSI
does not request elevation. The release workflow signs the launcher and the MSI when these
repository secrets are configured:

- `WINDOWS_CERTIFICATE`: base64-encoded PFX certificate
- `WINDOWS_CERTIFICATE_PASSWORD`: PFX password

Without the secrets the workflow still produces a working unsigned MSI.
