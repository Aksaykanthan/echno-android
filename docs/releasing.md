# Releasing

No production release has been made yet. The `prod` flavor still points at `.invalid` addresses, on
purpose: set `API_BASE_URL` and `AUTH_ISSUER` in [`app/build.gradle.kts`](../app/build.gradle.kts) once
production exists.

## Signing

Release builds are signed when `keystore.properties` is in the root of the project, and come out unsigned
when it isn't. The file and the keystore are git-ignored. Never commit either; keep both, with a backup,
wherever the team keeps its secrets. An app can only be updated by a build signed with the same key.

```properties
# Relative to the root of the project, or an absolute path.
storeFile=echno-release.jks
storePassword=…
keyAlias=echno
keyPassword=…
```

To make the key, once:

```bash
keytool -genkeypair -v -keystore echno-release.jks -alias echno -keyalg RSA -keysize 4096 -validity 10000
```

Build, then check who signed it:

```bash
./gradlew assembleProdRelease
$ANDROID_HOME/build-tools/<version>/apksigner verify --print-certs app/build/outputs/apk/prod/release/app-prod-release.apk
```

## Version numbers

Both are in `defaultConfig` in `app/build.gradle.kts`.

* `versionCode` goes up by one for every build that leaves the team, test builds included. Android and
  Google Play refuse one that isn't higher than the last, and a number is never used again.
* `versionName` is what people see: `major.minor.patch`.

Raise them in a pull request of their own, `chore: release 0.2.0`, and tag the merged commit `v0.2.0`.
