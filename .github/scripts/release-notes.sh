#!/usr/bin/env bash
set -euo pipefail

# 生成简洁的 GitHub Release 说明（更新内容 + 已通过测试平台 + APK SHA-256）
# 用法: release-notes.sh <formal|prerelease> <tag> <version> <short_sha> <out_file> <apk_path> [apk_path...]
# 在仓库根目录（已 checkout 且 fetch-depth: 0、含 tags）执行。
# 更新内容：优先读取仓库根目录 RELEASE_NOTES.md（存在且非空时原样使用）；
# 否则从上一 tag..HEAD 的提交记录中过滤非用户向提交（文档/发布规范/内部工程类等），兜底只保留功能性更新，
# 不限制条数（简洁表述即可，优先保留用户可感知的功能/改进/修复）。
# 「已通过测试平台」自动提取自 README.md 的「测试环境」章节；更新测试设备时只需改 README.md。
# 所有仓库内路径均按脚本所在位置推导仓库根目录（.github/scripts/../..）。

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

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"
README_PATH="${README_PATH:-${REPO_ROOT}/README.md}"
NOTES_PATH="${RELEASE_NOTES_PATH:-${REPO_ROOT}/RELEASE_NOTES.md}"

UPDATES=""
if [ -f "$NOTES_PATH" ] && [ -n "$(tr -d '[:space:]' < "$NOTES_PATH")" ]; then
  UPDATES="$(cat "$NOTES_PATH")"
else
  PREV_TAG="$(git describe --tags --abbrev=0 --exclude="$TAG" HEAD 2>/dev/null || true)"
  RAW_COMMITS=""
  if [ -n "$PREV_TAG" ]; then
    RAW_COMMITS="$(git log "${PREV_TAG}..HEAD" --pretty='%s' 2>/dev/null || true)"
  fi
  if [ -z "$RAW_COMMITS" ]; then
    RAW_COMMITS="$(git log -n 100 --pretty='%s' HEAD 2>/dev/null || true)"
  fi
  # 兜底过滤：剔除文档/发布规范与内部工程类提交，保留功能性提交，不限制条数
  UPDATES="$(printf '%s\n' "$RAW_COMMITS" \
    | grep -Eiv '文档|README|发布说明|Release|发布规则|发布规范|HANDOFF|TASKS|AGENTS|BUILD|NOTES|笔记|规范|重构|单元测试|CI|workflow|Gradle|依赖升级|版本号' \
    | grep -v '^[[:space:]]*$' \
    | sed 's/^[[:space:]]*/- /' || true)"
  if [ -z "$UPDATES" ]; then
    UPDATES="- 常规维护与问题修复"
  fi
fi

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

sha256_of() {
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$1" | awk '{print $1}'
  else
    shasum -a 256 "$1" | awk '{print $1}'
  fi
}

mkdir -p "$(dirname "$OUT")"

{
  if [ "$KIND" = "prerelease" ]; then
    echo "> 测试构建，仅供测试。"
    echo
  fi
  echo "## 更新内容"
  echo
  echo "$UPDATES"
  echo
  echo "## 已通过测试平台"
  echo
  if [ -n "$TEST_PLATFORMS" ]; then
    echo "$TEST_PLATFORMS"
  else
    echo "- 暂未记录（见仓库 README「测试环境」）"
  fi
  echo
  echo "## SHA-256"
  echo
  for apk in "$@"; do
    APK_NAME="$(basename "$apk")"
    SHA256="$(sha256_of "$apk")"
    case "$APK_NAME" in
      *-debug.apk) echo "- \`${APK_NAME}\`（测试包）：\`${SHA256}\`" ;;
      *) echo "- \`${APK_NAME}\`：\`${SHA256}\`" ;;
    esac
  done
} > "$OUT"

echo "Generated $OUT (kind=$KIND, tag=$TAG, version=$VERSION, sha=$SHORT_SHA, apks=$#)"
