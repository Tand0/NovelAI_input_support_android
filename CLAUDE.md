# CLAUDE.md

## Dependencies and license notices

When you add, remove or change a runtime dependency (in `app/build.gradle` or
`gradle/libs.versions.toml`, including a change that brings in a new transitive library),
update both of these in the same change:

- `ENTRIES` in `app/src/main/java/com/github/tand0/naiview/license/OssLicenseActivity.java`
  (the in-app open source license screen). If the library has a NOTICE file or a license other
  than Apache-2.0, copy its text from the library's jar (`META-INF/NOTICE*`, `META-INF/LICENSE*`)
  and put the license text in `app/src/main/assets/licenses/`.
- The "Libraries" section of `README.md`.

To see the libraries that end up in the app:

```bash
./gradlew :app:dependencies --configuration releaseRuntimeClasspath
```

## Build settings and README

The "Requirements" section and the platform / API / language / Gradle badges of `README.md` list the build
versions by hand. When you change any of these, update the README in the same change:

| Setting | Where |
| --- | --- |
| `minSdk`, `compileSdk`, `compileSdkMinor`, `targetSdk`, `buildToolsVersion` | `app/build.gradle` |
| `sourceCompatibility` / `targetCompatibility` (Java level) | `app/build.gradle` |
| Android Gradle Plugin version (`agp`) | `gradle/libs.versions.toml` |
| Gradle version | `gradle/wrapper/gradle-wrapper.properties` |
| JDK used by the Gradle daemon | `gradle/gradle-daemon-jvm.properties` |
