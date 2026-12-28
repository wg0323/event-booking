#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
set -a
source "$ROOT/deploy/.env"
set +a
BASE="http://127.0.0.1:8848/nacos"
# 1) 初始化 admin 密码（已初始化时接口会失败，忽略）
curl -s -m 10 -X POST "$BASE/v3/auth/user/admin" --data-urlencode "password=${NACOS_PASSWORD:-nacos}" >/dev/null || true
# 2) 登录获取 accessToken
TOKEN=$(curl -s -m 10 -X POST "$BASE/v3/auth/user/login" --data-urlencode "username=nacos" --data-urlencode "password=${NACOS_PASSWORD:-nacos}" | python -c "import sys,json;print(json.load(sys.stdin).get('accessToken',''))")
if [ -z "$TOKEN" ]; then echo "Nacos login failed"; exit 1; fi
# 3) 创建 dev 命名空间（已存在时忽略失败）
curl -s -m 10 -X POST "$BASE/v3/admin/core/namespace" -H "accessToken: $TOKEN" \
  --data-urlencode "namespaceId=dev" --data-urlencode "namespaceName=dev" --data-urlencode "namespaceDesc=local dev" >/dev/null || true
# 4) 发布配置
cd "$ROOT"
for f in deploy/nacos/*.yaml; do
  dataId="$(basename "$f")"
  resp=$(curl -s -m 10 -X POST "$BASE/v3/admin/cs/config" -H "accessToken: $TOKEN" \
    --data-urlencode "dataId=$dataId" --data-urlencode "groupName=DEFAULT_GROUP" \
    --data-urlencode "namespaceId=dev" --data-urlencode "content@$f")
  echo "$dataId => $resp"
done
