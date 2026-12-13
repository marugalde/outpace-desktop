# Outpace Desktop

Outpace Desktop is a Kotlin and Compose Multiplatform adaptation of the Outpace Android app.
It manages an official Outpace Engine binary and hands streams to external desktop players.

## Upstream projects

- **Android application (primary UI and behavior reference):**
  [outpace-stream/outpace-android](https://github.com/outpace-stream/outpace-android)
- **Outpace Engine (separate Rust project and official binary releases):**
  [outpace-stream/outpace-engine](https://github.com/outpace-stream/outpace-engine)

This desktop project is an independent adaptation. It does not include or modify either upstream
repository. Engine binaries are downloaded from the Engine project's official GitHub releases.
The Engine remains a separate work and is subject to its own license and notices; see its
[LICENSE](https://github.com/outpace-stream/outpace-engine/blob/main/LICENSE).
The app icon and in-app brand mark use artwork from the Android project's
[`logo.svg`](https://github.com/outpace-stream/outpace-android/blob/main/docs/assets/logo.svg).

## License

Outpace Desktop is licensed under the **GNU Affero General Public License, version 3**
(AGPL-3.0), matching the primary Android reference project
([Android license](https://github.com/outpace-stream/outpace-android/blob/main/LICENSE)).
See [LICENSE](LICENSE) for the full license text. Copyright and license terms for third-party
dependencies and separately distributed Engine binaries remain with their respective projects.

## Development

Requirements:

- JDK 21
- Gradle (the checked-in wrapper is recommended)

```bash
./gradlew run
./gradlew test
./gradlew package
```

## Releases

The `Release` GitHub Actions workflow verifies pull requests and creates releases from `main`
when commits follow Conventional Commits. Use `feat:` for a minor release, `fix:` or `perf:` for
a patch release, and `!` or a `BREAKING CHANGE:` footer for a major release. Other commit types
do not publish a release.

For an initial or explicitly versioned preview, run the workflow manually and provide a plain
semantic version such as `0.1.0`; manual releases are published as GitHub prereleases.

Each release includes native Windows MSI, macOS DMG, and Linux DEB packages, plus a Linux
portable application bundle (`.tar.gz`) and platform-specific runnable JARs. Linux x64 and ARM64
are built separately; macOS Intel and Apple Silicon are built separately. Artifacts are versioned
from the semantic-release tag.

The Windows MSI installs per user (no UAC prompt), uses a stable upgrade UUID, and closes a
running Outpace app and engine before installing an update. Optional code-signing secrets and the
custom MSI task are documented in [docs/BUILD.md](docs/BUILD.md).

Engine binaries are stored under the application config directory:

- Linux: `$XDG_CONFIG_HOME/outpace/engines/<version>/outpace` or `~/.config/outpace/...`
- macOS: `~/Library/Application Support/Outpace/engines/<version>/outpace`
- Windows: `%APPDATA%\Outpace\engines\<version>\outpace.exe`

Installed versions can be removed from Settings. Stopping or quitting the app terminates every
engine process started from this directory, including an engine left behind by an earlier app
run. On the next launch the app adopts a still-running engine instead of spawning a duplicate.

