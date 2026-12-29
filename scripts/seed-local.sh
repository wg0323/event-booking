#!/usr/bin/env bash
# 本地初始化数据库并导入真实感种子数据（手工执行脚本，应用启动不自动执行）
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
set -a
source deploy/.env
set +a
if [ -z "${SEED_DEV_PASSWORD:-}" ]; then echo "SEED_DEV_PASSWORD 未配置"; exit 1; fi
CRYPTO_JAR=$(find "$HOME/.m2/repository/org/springframework/security/spring-security-crypto" -name "spring-security-crypto-6.*.jar" | sort | tail -1)
JCL_JAR=$(find "$HOME/.m2/repository/org/springframework/spring-jcl" -name "spring-jcl-6.*.jar" | sort | tail -1)
HASH=$(java -cp "$CRYPTO_JAR:$JCL_JAR" scripts/PasswordHashTool.java "$SEED_DEV_PASSWORD" | tr -d '\r\n')
MYSQL="docker exec -i event-booking-mysql mysql -uroot -p${MYSQL_ROOT_PASSWORD} --default-character-set=utf8mb4"
sed "s|{{DB_PASSWORD}}|${DB_PASSWORD}|g" db/init/00-databases.sql.template | $MYSQL
for svc in auth catalog ticketing subscription notification order payment; do
  $MYSQL < "db/${svc}/01-schema.sql"
done
python - "$HASH" <<'PY' | $MYSQL
import sys
from pathlib import Path
text = Path('db/auth/seed/01-seed.sql').read_text(encoding='utf-8')
sys.stdout.write(text.replace('{{SEED_PASSWORD_HASH}}', sys.argv[1]))
PY
for svc in catalog ticketing subscription notification order payment; do
  $MYSQL < "db/${svc}/seed/01-seed.sql"
done
echo "seed data applied"
python scripts/seed_media.py
