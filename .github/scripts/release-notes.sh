#!/usr/bin/env bash
set -euo pipefail

# 生成简洁的 GitHub Release 说明（更新内容 + APK SHA-256 + 已通过测试平台 + 简短安装提示）
# 用法: release-notes.sh <formal|prerelease> <tag> <version> <short_sha> <out_file> <apk_path> [apk_path...]
# 在仓库根目录（已 checkout 且 fetch-depth: 0、含 tags）执行。
# 「已通过测试平台」自动提取自 README.md 的「测试环境」章节；更新测试设备时只需改 README.md。
# 需要依赖 README.md 时以脚本所在位置推导仓库根目录（.github/scripts/../..）。

KIND="${1:?kind required: formal|prerelease}"
TAG="${2:?tag required}"
VERSION="${3:?version required}"
SHORT_SHA="${4:?short_sha required}"
OUT="${5:?out_file required}"
shift 5

case "$KIND" in
  formal|prerelease) ;;
  *) echo "unknown kind: $KIND" >&2; exit 1 ;;
esac

[ "$#" -ge 1 ] || { echo "at least one apk_path required" >&2; exit 1; }
for apk in "$@"; do
  [ -f "$apk" ] || { echo "APK not found: $apk" >&2; exit 1; }
done

# 找上一个版本 tag（排除当前 tag 本身），取上一个 tag 到 HEAD 的提交记录
PREV_TAG="$(git describe --tags --abbrev=0 --exclude="$TAG" HEAD 2>/dev/null || true)"
COMMITS=""
if [ -n "$PREV_TAG" ]; then
  COMMITS="$(git log "${PREV_TAG}..HEAD" --pretty='- %s (%h)' 2>/dev/null || true)"
fi
if [ -z "$COMMITS" ]; then
  COMMITS="$(git log -n 20 --pretty='- %s (%h)' HEAD 2>/dev/null || true)"
fi
if [ -z "$COMMITS" ]; then
  COMMITS="- 暂无提交记录"
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
README_PATH="${README_PATH:-${SCRIPT_DIR}/../../README.md}"

extract_test_platforms() {
  [ -f "$README_PATH" ] || return 0
  awk '
    /^##[[:space:]]+测试环境/ { in_sec=1; next }
    in_sec && /^##[[:space:]]/ { exit }
    in_sec && /^\|/ {
      if (!header_seen) { header_seen=1; next }
      if ($0 ~ /^[|[:space:]:-]+$/) next
      line=$0
      sub(/^\|/, "", line)
      sub(/\|[[:space:]]*$/, "", line)
      n=split(line, cells, "|")
      out=""
      for (i=1; i<=n; i++) {
        gsub(/^[[:space:]]+|[[:space:]]+$/, "", cells[i])
        if (cells[i] != "") out = out (out == "" ? "" : " / ") cells[i]
      }
      if (out != "") print "- " out
    }
  ' "$README_PATH"
}
TEST_PLATFORMS="$(extract_test_platforms || true)"

mkdir -p "$(dirname "$OUT")"

{
  echo "# NNU Helper ${TAG}"
  echo
  if [ "$KIND" = "prerelease" ]; then
    echo "> 测试构建（prerelease），仅供测试，请勿用于正式分发。"
    echo
  fi
  echo "## 更新内容"
  echo
  echo "$COMMITS"
  echo
  echo "## 校验"
  echo
  echo "- 版本：${VERSION}（Commit \`${SHORT_SHA}\`）"
  for apk in "$@"; do
    APK_NAME="$(basename "$apk")"
    SHA256="$(
      if command -v sha256sum >/dev/null 2>&1; then
        sha256sum "$apk" | awk '{print $1}'
      else
        shasum -a 256 "$apk" | awk '{print $1}'
      fi
    )"
    APK_SIZE="$(wc -c < "$apk" | tr -d ' ')"
    echo "- \`${APK_NAME}\`（${APK_SIZE} 字节）：\`${SHA256}\`"
  done
  echo
  echo "## 已通过测试平台"
  echo
  if [ -n "$TEST_PLATFORMS" ]; then
    echo "$TEST_PLATFORMS"
  else
    echo "- 暂未记录（见仓库 README「测试环境」）"
  fi
  echo
  echo "## 安装"
  echo
  echo "- 下载对应 APK，可用 \`sha256sum <文件名>\` 校验上方 SHA-256 后覆盖安装（首次安装需允许「安装未知来源应用」）。"
  echo "- \`debug\` 为测试包；\`release\` 为正式包。"
} > "$OUT"

echo "Generated $OUT (kind=$KIND, tag=$TAG, apks=$#)"
