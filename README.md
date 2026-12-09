# Nataphon Compatibility Patches

Targeted Android app compatibility fixes, distributed as a third-party bundle for Morphe Manager and Morphe Desktop. This project is independent of Morphe and the patched applications.

## Current status

Experimental. The Azar patch passes unique-fingerprint validation against Azar 7.16.0 (arm64-v8a, version code 3050, minimum SDK 32). A patched APK was mounted on the test phone, its visibility verified inside the Azar process, and the user confirmed the previously failing flow now works. Reboot persistence is configured but has not yet been tested. No release or community-directory listing is available yet.

## Azar: built-in display compatibility

Some ROMs mark the physical default screen with Android's presentation-display flag. Azar's mirroring scan can treat that screen as an external display unless the phone model appears in its remotely supplied exception list.

This patch skips display ID 0 in that scan. It retains the existing checks for other displays and does not change other recording detectors. It does not enable recording or change screenshot/window security flags.

A local model-list preference edit is not a durable alternative: the app restored its configuration on startup in our test. See [the diagnosis and validation limits](docs/azar-display-compatibility.md).

Only the exact target above is supported. New versions must be checked again rather than force-patched. APKs, app data, and signing keys are not distributed in this repository.

## Patches

<!-- PATCHES_START -->
The release workflow will generate this list when a release is published.
<!-- PATCHES_END -->

## Development

Use Java 21 and the official Morphe template build:

```sh
./gradlew :patches:buildAndroid
```

GitHub Packages authentication is required by the upstream build dependencies. CI uses its repository-scoped `GITHUB_TOKEN`; do not commit credentials. Android-ready bundles are built into `patches/build/libs/`. A plain JVM JAR renamed to `.mpp` is insufficient for Android.

Apply the bundle to a legally obtained matching APK with Morphe Desktop's `--validate` option. Inspect the result report and validation log; an exit code alone does not prove validation succeeded. Then run the actual-APK regression check (requires Python and `androguard`):

```sh
python3 tools/verify_azar_patch.py original.apk patched.apk
```

Develop on `dev`, use semantic commits, and publish through the existing release workflow. Do not manually edit generated patch metadata or upload replacement release files.

## License

[GPL v3](LICENSE). Upstream attribution and trademark conditions are retained in [NOTICE](NOTICE).
