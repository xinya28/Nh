#!/usr/bin/env bash
set -euo pipefail

# 生成 GitHub Release 说明（格式参照 ClassIsland releases）
# - 预发布：顶部 [!caution] 警告块 + 更新内容 + 校验和与下载链接 + 已通过测试平台
# - 正式版：更新内容 + 校验和与下载链接 + 已通过测试平台
# 用法: release-notes.sh <formal|prerelease> <tag> <version> <version_code> <short_sha> <out_file> <apk_path> [apk_path...]
# 在仓库根目录（已 checkout 且 fetch-depth: 0、含 tags）执行。
# 更新内容：优先读取仓库根目录 RELEASE_NOTES.md（存在且非空时原样使用）；
# 推荐使用 `## 🚀 新增功能与优化`、`## 🐛 Bug 修复`、`## ⚠️ 破坏性更改` 等子标题，
# 条目以 `- 【模块】...` 开头（与 ClassIsland 风格一致）。
# 否则从上一 tag..HEAD 的提交记录中过滤非用户向提交（文档/发布规范/内部工程类等），
# 兜底只保留功能性更新并置于 `## 🚀 新增功能与优化` 下。
# 「已通过测试平台」自动提取自 README.md 的「测试环境」章节；更新测试设备时只需改 README.md。

KIND="${1:?kind required: formal|prerelease}"
TAG="${2:?tag required}"
VERSION="${3:?version required}"
VERSION_CODE="${4:?version_code required}"
SHORT_SHA="${5:?short_sha required}"
OUT="${6:?out_file required}"
shift 6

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
REPO_SLUG="${GITHUB_REPOSITORY:-xinya28/Nh}"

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
  if ! printf '%s\n' "$UPDATES" | grep -q '^## '; then
    UPDATES="$(printf '## 🚀 新增功能与优化\n\n%s' "$UPDATES")"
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

mkdir -p "$(dirname "$OUT")"

{
  if [ "$KIND" = "prerelease" ]; then
    echo '> [!caution]'
    echo '> # 警告！当前版本为预发布测试构建'
    echo '>'
    echo "> 当前版本 \`${VERSION}\`（${VERSION_CODE}）为开发测试构建，可能不稳定，仅供测试使用，请勿作为正式版本长期使用。正式版本请使用[稳定版](https://github.com/${REPO_SLUG}/releases/latest)。"
    echo
  fi
  echo "$UPDATES"
  echo
  echo '---'
  echo
  echo '## 校验和与下载链接'
  echo
  echo '> [!important]'
  echo '> 下载时请注意核对文件 SHA-256 是否正确。'
  echo
  echo '| 文件名 | SHA-256 |'
  echo '| --- | --- |'
  for apk in "$@"; do
    name="$(basename "$apk")"
    sha="$(sha256sum "$apk" | awk '{print toupper($1)}')"
    url="https://github.com/${REPO_SLUG}/releases/download/${TAG}/${name}"
    echo "| [${name}](${url}) | ${sha} |"
  done
  echo
  echo '## 已通过测试平台'
  echo
  if [ -n "$TEST_PLATFORMS" ]; then
    echo "$TEST_PLATFORMS"
  else
    echo '- 暂未记录（见仓库 README「测试环境」）'
  fi
} > "$OUT"

echo "Generated $OUT (kind=$KIND, tag=$TAG, version=$VERSION, version_code=$VERSION_CODE, sha=$SHORT_SHA, apks=$#)"
