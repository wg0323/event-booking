#!/usr/bin/env bash
# 仅用于本地开发：清空 5 个业务库、清空开发队列与 Redis、重新导入种子数据（不删除容器与卷）
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
set -a
source deploy/.env
set +a
docker exec event-booking-mysql mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" -e "\
DROP DATABASE IF EXISTS event_booking_auth; \
DROP DATABASE IF EXISTS event_booking_catalog; \
DROP DATABASE IF EXISTS event_booking_subscription; \
DROP DATABASE IF EXISTS event_booking_notification; \
DROP DATABASE IF EXISTS event_booking_ticketing; \
DROP DATABASE IF EXISTS event_booking_order; \
DROP DATABASE IF EXISTS event_booking_payment;"
for q in event-booking.notification.request event-booking.subscription.catalog event-booking.dead event-booking.order.payment event-booking.order.catalog event-booking.ticketing.order event-booking.ticketing.catalog event-booking.subscription.ticketing event-booking.catalog.order; do
  docker exec event-booking-rabbitmq rabbitmqctl purge_queue "$q" >/dev/null 2>&1 || true
done
docker exec event-booking-redis redis-cli FLUSHDB >/dev/null
bash scripts/seed-local.sh
echo "local dev data reset done"
