# Versioning & Releasing

**English** | [简体中文](RELEASING.zh-CN.md)

## Versioning policy

**`versionName` = `MAJOR.MINOR.PATCH`** (semantic)

| Part | Bump when | Example |
|---|---|---|
| **MAJOR** | Breaking changes: Subsonic protocol/storage schema changes, settings migration, re-login required | 1.x → 2.0 |
| **MINOR** | Backwards-compatible features | 1.0 → 1.1 |
| **PATCH** | Fixes only | 1.0.0 → 1.0.1 |

**`versionCode` = `10000 × MAJOR + 100 × MINOR + PATCH`** (monotonic, derivable)

```
1.0.0  → 10000
1.2.3  → 10203
1.10.0 → 11000
2.0.0  → 20000
```

Rules:
- Versions live in `android/app/build.gradle.kts`; **one release = one commit**
  tagged `v<versionName>`
- **`versionCode` derives from `versionName` in the build file — never
  hand-compute it.** The first v1.10.0 upload shipped a hand-computed
  `10100` (below v1.8.1's `10801`), so Android refused the "downgrade" and
  blocked every 1.8.x/1.9.x → 1.10.0 upgrade; the same-day re-release derives
  `11000` from the name
- `PATCH` maxes at 99 within a MINOR, `MINOR` at 99 within a MAJOR — bump the
  next part when exceeded
- Pre-releases: `1.1.0-beta1` (suffix in versionName, versionCode = 10100)

## Release checklist

1. **Freeze**: roadmap entries for the version are ✅, tests green
   ```bash
   cd android && JAVA_HOME=/usr/lib/jvm/java-17-openjdk \
     ./gradlew :app:testDebugUnitTest connectedDebugAndroidTest
   ```
2. **Bump** `versionName` in `app/build.gradle.kts` (`versionCode` derives
   from it — sanity-check the derived number is **strictly greater** than the
   previous release's) **and write `docs/CHANGELOG-<versionName>.md`** — release notes in the `docs/CHANGELOG-1.3.0.md`
   style (the *why*, not the diff)
3. **Release build** (R8 minified + signed; artifacts named `PixelDrome-<versionName>.apk` /
   `.aab` — debug gets a `-debug` suffix):
   ```bash
   ./gradlew :app:bundleRelease :app:assembleRelease
   ```
   - Signing credentials in `android/keystore.properties` (**never committed**):
     ```properties
     storeFile=/path/to/pixeldrome-release.jks
     storePassword=...
     keyAlias=pixeldrome
     keyPassword=...
     ```
   - Losing the keystore means losing the ability to update the app — back it up offline
4. **Device smoke test**: install the release APK and walk
   login → play → offline → settings
5. **Publish**:
   ```bash
   git tag v<versionName> && git push origin v<versionName>
   gh release create v<versionName> \
     android/app/build/outputs/apk/release/PixelDrome-<versionName>.apk \
     --title "PixelDrome <versionName>" --notes-file docs/CHANGELOG-<versionName>.md
   ```
6. **Roadmap review (post-release audit)** — reconcile the living docs with
   what actually shipped, in the round tradition
   (`docs: roadmap review round N — post-vX.Y.Z audit`). The tag is the ground
   truth the audit checks against:
   ```bash
   # journey step count vs every living-doc mention
   grep -c "// --- [0-9]" android/app/src/androidTest/java/com/pixeldrome/player/SetupJourneyE2eTest.kt
   grep -rn -- "-step\|步" docs/ROADMAP*.md README*.md
   # every §6 version date against its tag
   for t in $(git tag); do echo "$t $(git log -1 --format=%ci $t)"; done
   # en/zh structural parity + parked-item cross-refs
   for f in docs/ROADMAP.md docs/ROADMAP.zh-CN.md; do echo "$f $(grep -c '^### ' $f) $(grep -c '^|' $f)"; done
   ```
   Conventions the audit upholds:
   - released changelogs are **immutable** — they record their own era's numbers
   - `docs/DESIGN.md` must describe what shipped (specs drift as features land)
   - milestone result text avoids volatile counts ("the bilingual journey
     stays green", not "the 48-step journey")
7. **Store listing** (optional): upload the AAB + screenshots + copy in the
   `docs/DESIGN.md` voice

## Internal test channel

- `assembleDebug` APKs for internal distribution (debug keys only)
- Real-device regression via `scripts/e2e/` (see its README — note the silence policy)
