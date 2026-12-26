#!/usr/bin/env bash
set -euo pipefail

# 生成 GitHub Release 说明（更新内容 + APK SHA-256 + 安装说明）
# 用法: release-notes.sh <release|debug> <tag> <version> <short_sha> <apk_path> <out_file>
# 在仓库根目录（已 checkout 且 fetch-depth: 0、含 tags）执行。

KIND="${1:?kind required: release|debug}"
TAG="${2:?tag required}"
VERSION="${3:?version required}"
SHORT_SHA="${4:?short_sha required}"
APK_PATH="${5:?apk_path required}"
OUT="${6:?out_file required}"

case "$KIND" in
  release|debug) ;;
  *) echo "unknown kind: $KIND" >&2; exit 1 ;;
esac

[ -f "$APK_PATH" ] || { echo "APK not found: $APK_PATH" >&2; exit 1; }

APK_NAME="$(basename "$APK_PATH")"
SHA256="$(
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$APK_PATH" | awk '{print $1}'
  else
    shasum -a 256 "$APK_PATH" | awk '{print $1}'
  fi
)"
APK_SIZE="$(wc -c < "$APK_PATH" | tr -d ' ')"

# 找上一个版本 tag（排除当前 tag 本身），取上一个 tag 到 HEAD 的提交记录
PREV_TAG="$(git describe --tags --abbrev=0 --exclude="$TAG" HEAD 2>/dev/null || true)"
COMMITS=""
RANGE_DESC=""
if [ -n "$PREV_TAG" ]; then
  COMMITS="$(git log "${PREV_TAG}..HEAD" --pretty='- %s (%h)' 2>/dev/null || true)"
  if [ -n "$COMMITS" ]; then
    RANGE_DESC="\`${PREV_TAG}..HEAD\`"
  fi
fi
if [ -z "$COMMITS" ]; then
  COMMITS="$(git log -n 20 --pretty='- %s (%h)' HEAD 2>/dev/null || true)"
  RANGE_DESC="最近 20 次提交（未找到可用的上一版本 tag）"
fi
if [ -z "$COMMITS" ]; then
  COMMITS="- 暂无提交记录"
fi

mkdir -p "$(dirname "$OUT")"

{
  echo "# NNU Helper ${TAG}"
  echo
  if [ "$KIND" = "debug" ]; then
    echo "> **此版本为 debug 测试包 / prerelease，仅供测试，不用于正式分发。**"
    echo
  fi
  echo "## 更新内容"
  echo
  echo "$COMMITS"
  echo
  echo "提交范围：${RANGE_DESC}"
  echo
  echo "## 校验"
  echo
  echo "- 版本：${VERSION}"
  echo "- Commit：\`${SHORT_SHA}\`"
  echo "- 安装包：\`${APK_NAME}\`（${APK_SIZE} 字节）"
  echo "- SHA-256："
  echo
  echo '```text'
  echo "${SHA256}  ${APK_NAME}"
  echo '```'
  echo
  echo "## 安装说明"
  echo
  echo "1. 下载 \`${APK_NAME}\`。"
  echo "2. 可选：校验 SHA-256，与上方 SHA-256 值比对："
  echo
  echo '```bash'
  echo "sha256sum ${APK_NAME}   # macOS: shasum -a 256 ${APK_NAME}"
  echo '```'
  echo
  if [ "$KIND" = "debug" ]; then
    echo "3. 本包为 debug 构建，包含调试信息，仅供测试与问题排查，请勿用于正式分发。"
  else
    echo "3. 覆盖安装或卸载旧版后安装，首次安装需允许「安装未知来源应用」。"
  fi
} > "$OUT"

echo "Generated $OUT (kind=$KIND, apk=$APK_NAME, sha256=$SHA256)"
