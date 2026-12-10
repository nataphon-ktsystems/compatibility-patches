# Experimental local female filter

This is an experiment for Azar 7.16.0 arm64-v8a (3050), not a server-side premium unlock. It is not part of stable v1.0.0 and is disabled by default in the patch bundle.

The profile-received hook runs after the current MatchInfo is stored and before the ordinary-match path starts local WebRTC. It handles only the ordinary MatchResponse wrapper; direct calls and Azar Pick are outside the experiment. Female metadata continues through the original code. Male metadata uses the existing STOP_BY_SKIP transition. Missing or hidden gender stops through STOP_BY_BUTTON. It does not infer gender from images or override a hidden-gender flag.

At the user’s request, the helper has no artificial skip count or test timer. Rejections use the normal sequential stop/skip path; server errors, backoff, and manual Stop remain unchanged. A stop decision stays latched until the process restarts. Duplicate nonmatching profile messages are consumed without another skip. No request parallelism, premium entitlement edits, request-price edits, safety-check removal, or automatic matching start is included.

Use All/Both as the normal server-side selection during the user-driven test. Do not select a paid server-side filter and assume this patch changes its charge. Only the user starts a live session.

Validation so far:

- Pure Java policy tests cover female acceptance, hidden/unknown rejection, duplicate suppression, continued skipping beyond the former budget, and latched metadata stops.
- Morphe --validate passes on the exact target, alongside the existing display fix.
- Exported bytecode contains the ordinary-match guard and existing stop/skip enum transitions before local WebRTC startup.
- Signed APK passes apksigner verification.
- Temporary on-device mount is verified by the APK hash inside Azar's own process.
- The user confirmed the uncapped sequential filter works. A focused capture recorded 22 male rejections before female acceptance, spanning 33.193 seconds from the first logged candidate; median replacement gap was 1.199 seconds. This does not isolate server/network time or establish a server rate limit.

The tested installation now uses the existing version-guarded Morphe module for the combined display fix, local filter, and settings. The preceding display-only APK and module metadata were backed up before replacement, with a guarded rollback. The installed process sees the expected APK. Boot persistence is configured, but an actual reboot is not yet tested. No app data is cleared.

Run policy tests locally:

```sh
mkdir -p patches/build/policy-tests
javac --release 17 -d patches/build/policy-tests \
  extensions/extension/src/main/java/cc/ktsystems/compatibility/azar/ClientGenderPolicy.java \
  tools/tests/ClientGenderPolicyTest.java
java -cp patches/build/policy-tests ClientGenderPolicyTest
```

## Runtime feedback settings

Account settings includes a **Client filter settings** button. It opens an in-app full-screen panel with **Off** (default), **Summary**, and **Every candidate** feedback. Summary reports every five rejected candidates, acceptance, and metadata stops; Every candidate also reports each rejection and its candidate-to-candidate gap. A preview button tests toasts without starting matching. Modes apply immediately and are stored in the app's private `cc.ktsystems.compatibility.client_filter` preferences (`debug_feedback`, values 0–2).

Preferences load and save through a background executor. The matching hook reads the cached mode. Feedback text contains no match/profile identifiers. The settings panel reuses the existing account-settings activity and requires neither a newly registered component nor overlay permission.

Feedback unit tests cover summary cadence, off/verbose mode changes, duplicate suppression, search-count reset after acceptance, and human-readable stop messages. On-device checks passed for selection/save, mode persistence after force-stop/restart, preview toast, close/reopen through the account-settings entry, and dark-theme contrast. Feedback was restored to Off after testing. Light-theme rendering, rotation while the panel is open, and toast behavior during a new live match remain unverified.


The lifecycle hook has an APK regression check:

```sh
python3 tools/verify_settings_hooks.py patched.apk
```

The account-settings method reuses its Activity parameter register late in `onCreate`. The hook must run immediately after its initial superclass call, not at the return instruction. A real ART verification failure caught this during development; the corrected build opens successfully on-device.
