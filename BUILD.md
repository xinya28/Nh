# 构建与发布

## 环境要求

- JDK 21
- Android SDK（compileSdk 37，targetSdk 37）

部分环境使用 `toolchain.env` 设置 `JAVA_HOME` / `ANDROID_HOME` / `GRADLE_USER_HOME`。

## 构建

```bash
./gradlew --no-daemon :app:assembleDebug
./gradlew --no-daemon :app:assembleRelease
```

产物（按 ABI 分流，`arm64-v8a` 64 位与 `armeabi-v7a` 32 位各一份）：

- `app/build/outputs/apk/arm64/debug/app-arm64-debug.apk`、`app/build/outputs/apk/arm32/debug/app-arm32-debug.apk`
- `app/build/outputs/apk/arm64/release/app-arm64-release.apk`、`app/build/outputs/apk/arm32/release/app-arm32-release.apk`
- 按 ABI 分流通过 productFlavor `abi`（`arm64` = arm64-v8a、`arm32` = armeabi-v7a）实现；各变体的桌面图标资源在 `app/src/icon/<variant>/res`（`arm64Release` 基础、`arm64Debug` 加右上角扳手、`arm32Release` 加右下角 45° 斜线、`arm32Debug` 两者都有），由 `androidComponents.onVariants` 挂载。

包名（applicationId）：debug 为 `io.github.xinya28.Nh.debug`（通过 `applicationIdSuffix = ".debug"`），release 为 `io.github.xinya28.Nh`；两者可同时安装，互不覆盖。`namespace` 保持 `io.github.xinya28.Nh`。

## 密钥配置

签名盐值与协议固定口令通过仓库根目录的 `secrets.properties`（或同名环境变量）在构建期注入 `BuildConfig`。应用内不内置这些值，克隆仓库后直接构建时预设为空，电费与用水码等功能需先在本地配置才能使用。不要提交该文件：

```properties
NNU_SIGN_SECRET=<电费接口签名盐值>
NNU_UWC_DES_KEY=<生活用水协议 3DES key>
NNU_UWC_MERCHANT_KEY=<生活用水签名 merchantKey>
```

`toolchain.env`、`local.properties`、`secrets.properties` 及笔记文件 `*NOTES.md` 均不入库。

## 发布签名

release 包使用仓库根目录 `keystore.properties` 指定的密钥库签名（格式见 `keystore.properties.example`）：

```properties
storeFile=release.keystore
storePassword=<密钥库密码>
keyAlias=nh
keyPassword=<密钥库密码>
```

也可改用环境变量注入：`NH_RELEASE_STORE_FILE`、`NH_RELEASE_STORE_PASSWORD`、`NH_RELEASE_KEY_ALIAS`、`NH_RELEASE_KEY_PASSWORD`（相对路径按仓库根目录解析）。

四项配置齐全且密钥库文件存在时使用 release 签名；未配置时自动回退 debug 签名并输出提示，克隆仓库后可直接 `assembleRelease`（仅适合本地测试，不可用于正式发布）。

GitHub Actions 发布构建通过 4 个 Secrets 注入：`RELEASE_KEYSTORE_BASE64`（keystore 的 base64 编码）、`RELEASE_KEYSTORE_PASSWORD`、`RELEASE_KEY_ALIAS`、`RELEASE_KEY_PASSWORD`；`RELEASE_KEYSTORE_BASE64` 为空时跳过并回退 debug 签名。

当前 GitHub 仓库已配置上述 4 个 Secrets：release（rc）包由正式发布密钥签名（证书 SHA-256：`72:FD:D5:F2:E2:DB:D1:D1:92:D0:CB:1C:30:9E:BA:B4:EB:54:4F:F8:11:42:64:7F:5E:08:6B:77:9E:F0:50:0F`）。

debug 包使用仓库根目录入库的固定 `debug.keystore` 签名（`signingConfigs.debug` 显式指向该文件，alias `androiddebugkey`，storepass/keypass 均为 `android`，证书 SHA-256：`5D:5D:38:B7:35:2F:29:F6:34:A5:AC:5C:81:1E:E7:C4:9F:61:A7:3D:04:C0:F4:58:A7:47:6E:11:0B:97:E2:7C`），CI 与本地构建的 debug APK 签名一致，可互相覆盖安装。debug keystore 属于标准公开调试密钥，可放心入库（`.gitignore` 中 `*.keystore` 已加 `!debug.keystore` 例外）。

`keystore.properties`、`release.keystore` 等 `*.keystore`（`debug.keystore` 除外）、`*.jks` 均不入库；release 密钥仍只保存在本地或 GitHub Actions Secrets，请自行妥善备份密钥库与密码。

## 发布规范

- 分支流程：所有改动先在 `dev` 分支开发、验证并提交推送（`git push origin dev`）；在 `dev` 触发 `Build Release APK` 工作流（`workflow_dispatch`，tag 用当前版本号）自动发布 prerelease（如 `v0.7.0-pre-dev`），稳定后再合并/快进到 `main`（正式分支）；不要直接在 `main` 开发，也不要手工创建正式 Release。
- 触发 pre 构建：Actions → `Build Release APK` → Run workflow（分支选 `dev`，tag 填当前版本号），或 `gh workflow run release.yml --ref dev -f tag=v0.7.0`；非 `main` 分支自动生成 prerelease（tag 追加 `-pre-<分支名>`）；同一 tag 已有 prerelease 会先删除旧 release 与 tag，只保留本次构建的 4 个 APK（`arm64-v8a`、`armeabi-v7a` 各 release+debug）。
- 标题：`版本号-versionCode`（如 `0.7.0-19`），pre 与正式一致。
- 资产命名：`Nh_<versionCode>_android_<abi>_release.apk` / `Nh_<versionCode>_android_<abi>_debug.apk`（预发布，`<abi>` 为 `arm64-v8a` 或 `armeabi-v7a`）；正式 Release 仅 `Nh_<versionCode>_android_<abi>.apk`，**不放 debug 包**。
- 预发布同一 tag 构建会先删除旧 prerelease 与旧 tag，只保留本次的两个 APK。
- Release 正文格式参照 ClassIsland releases：预发布顶部 `> [!caution]` 警告块；更新内容使用 `## 🚀 新增功能与优化` / `## 🐛 Bug 修复` 等 Emoji 子标题，条目以 `- 【模块】...` 开头；文末自动生成 `## 校验和与下载链接`（文件名 + SHA-256 表格）与 `## 已通过测试平台`（自动取自 README「测试环境」）。
- 发版前在仓库根目录 `RELEASE_NOTES.md` 按 ClassIsland 风格写面向用户的更新内容（`## 🚀 新增功能与优化`、`## 🐛 Bug 修复`、`## ⚠️ 破坏性更改`、`## 🧹 改进`、`## 🗑️ 移除` 等子标题，条目 `- 【模块】...`；性能归改进，界面/交互只写“界面改进”或“交互改进”）；未写或为空时脚本自动过滤文档/内部工程类提交兜底。
