#!/usr/bin/env bash
# 本地启动单个后端服务：scripts/run-service.sh <jar 相对路径>
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
set -a
source deploy/.env
set +a
mkdir -p logs
exec java -Dfile.encoding=UTF-8 -jar "$1"
