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

产物：

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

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

`keystore.properties`、`*.keystore`、`*.jks` 均不入库，请自行妥善备份密钥库与密码。

## 发布规范

- 分支流程：所有改动先在 `dev` 分支开发、验证并提交推送（`git push origin dev`）；在 `dev` 触发 `Build Release APK` 工作流（`workflow_dispatch`，tag 用当前版本号）自动发布 prerelease（如 `v0.4.0-pre-dev`），稳定后再合并/快进到 `main`（正式分支）；不要直接在 `main` 开发，也不要手工创建正式 Release。
- 触发 pre 构建：Actions → `Build Release APK` → Run workflow（分支选 `dev`，tag 填当前版本号），或 `gh workflow run release.yml --ref dev -f tag=v0.4.0`；非 `main` 分支自动生成 prerelease（tag 追加 `-pre-<分支名>`）；同一 tag 已有 prerelease 会先删除旧 release 与 tag，只保留本次构建的 release+debug 两个 APK。
- 资产命名：`Nh-<versionName>-<commit短号7>-release.apk` / `Nh-<versionName>-<commit短号7>-debug.apk`。
- 正式 Release 可同时包含 release 与 debug 包；不稳定开发分支构建的产物放 prerelease。
- Release 正文：更新内容（功能性更新为主、不限条数）+ 已通过测试平台；资产 SHA-256 由 GitHub assets 显示，不在正文重复（测试平台自动取自 README「测试环境」，更新测试设备时同步维护该表）。
- 发版前在仓库根目录 `RELEASE_NOTES.md` 写面向用户的更新内容：以功能性更新（用户可感知的功能/改进/修复）为主，不限条数，简洁表述即可，不要为凑数写无关或内部细节；更新内容按 `### 更新`、`### 改进`、`### 修复`、`### 移除` 分子标题（按需）；性能类改动归入改进，不归修复；界面/交互类改动只写“界面改进”或“交互改进”，不展开细节；Release 会自动用作「更新内容」；未写或为空时脚本自动过滤文档/内部工程类提交，保留功能性提交生成兜底（不限条数）。
