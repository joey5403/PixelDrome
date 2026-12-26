# Versioning & releasing

[English](RELEASING.md) | **简体中文**

## 版本号规则 (Versioning policy)

**`versionName` = `MAJOR.MINOR.PATCH`**（语义化）

| 位 | 何时进位 | 例子 |
|---|---|---|
| **MAJOR** | 不兼容变更：Subsonic 协议/数据结构变化、设置或本地库 schema 迁移、需要重新登录 | 1.x → 2.0 |
| **MINOR** | 向后兼容的新功能 | 1.0 → 1.1 |
| **PATCH** | 仅修复，无新功能 | 1.0.0 → 1.0.1 |

**`versionCode` = `10000 × MAJOR + 100 × MINOR + PATCH`**（单调递增，可从版本号直接算出）

```
1.0.0 → 10000
1.2.3 → 10203
2.0.0 → 20000
```

规则：
- 版本号在 `android/app/build.gradle.kts` 中定义，**一个 release 一个 commit**，打 `v<versionName>` tag
- `PATCH` 在同一 MINOR 内最多到 99；`MINOR` 到 99；超出则进位 MAJOR
- pre-release：`1.1.0-beta1`（versionName 带后缀，versionCode 照常 = 10100）

## 发布流程 (Release checklist)

1. **冻结**：ROADMAP 中该版本条目全部 ✅，测试全绿
   ```bash
   cd android && JAVA_HOME=/usr/lib/jvm/java-17-openjdk \
     ./gradlew :app:testDebugUnitTest connectedDebugAndroidTest
   ```
2. **升版本**：更新 `build.gradle.kts` 的 `versionName`/`versionCode`（见上表），
   **并写 `docs/CHANGELOG-<versionName>.md`** —— 发布说明（参照 `CHANGELOG-1.3.0.md` 样式：写动机，不写 diff）
3. **Release 构建**（R8 压缩 + 签名；产物命名 `PixelDrome-<versionName>.apk` / `.aab`，debug 带 `-debug` 后缀）：
   ```bash
   ./gradlew :app:bundleRelease :app:assembleRelease
   ```
   - 签名凭据在 `android/keystore.properties`（**不入库**）：
     ```properties
     storeFile=/path/to/pixeldrome-release.jks
     storePassword=...
     keyAlias=pixeldrome
     keyPassword=...
     ```
   - 丢失 keystore = 无法更新线上应用，请离线备份
4. **真机冒烟**：安装 release APK，走一遍 登录→播放→离线→设置
5. **发布**：
   ```bash
   git tag v<versionName> && git push origin v<versionName>
   gh release create v<versionName> android/app/build/outputs/apk/release/PixelDrome-<versionName>.apk \
     --title "PixelDrome <versionName>" --notes-file docs/CHANGELOG-<versionName>.md
   ```
6. **商店上架**（如需）：上传 AAB + 截图 + `docs/DESIGN.md` 风格文案

## 内部测试渠道

- `assembleDebug` APK 直接分发（test-keys，仅内部）
- 真机回归依赖 `scripts/e2e/`（见其 README，注意静音策略）
