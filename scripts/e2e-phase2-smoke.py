#!/usr/bin/env python3
"""P0 阶段 2 交易闭环接口冒烟验证脚本。

覆盖：主办方收款账户/活动创建发布、票档配置、优惠码校验、下单幂等与锁库存、支付单幂等、
Mock 支付通知（重复/乱序/金额不符/失败重试）、查单补偿、超时关单释放、晚到支付补预留、
库存=1 并发零超卖、退款成功（票券作废/库存回库/优惠码退回/回流通知）、退款失败 Saga 补偿与重试、
活动取消（Seata AT 停售 + 未支付关单 + 已支付退款 Saga）、通知与主办方订单查询。

运行前确保 8 个后端服务、Seata TC 与中间件已启动且已导入种子数据（建议先执行 reset-local 脚本）。
"""
import base64
import concurrent.futures
import hashlib
import json
import os
import sys
import time
import uuid
from datetime import datetime, timedelta, timezone
from pathlib import Path

import requests

GW = "http://127.0.0.1:8080"
SEED_EMAILS = [
    "linxiao@example.com",
    "chenyu@example.com",
    "zhouning@example.com",
    "suman@example.com",
    "guchuan@example.com",
    "xuzhi@example.com",
]
passed = 0
failed = []


def load_seed_password():
    value = os.environ.get("SEED_DEV_PASSWORD", "").strip()
    if value:
        return value
    env_file = Path(__file__).resolve().parent.parent / "deploy" / ".env"
    if env_file.exists():
        for line in env_file.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line.startswith("SEED_DEV_PASSWORD="):
                value = line.split("=", 1)[1].strip()
                break
    if not value:
        raise RuntimeError("SEED_DEV_PASSWORD 未配置")
    return value


SEED_PASSWORD = load_seed_password()


def check(condition, name, detail=""):
    global passed
    if condition:
        passed += 1
        print(f"PASS {name}")
    else:
        failed.append(f"{name} {detail}".strip())
        print(f"FAIL {name} {detail}".strip()[:500])


def digest(data: bytes) -> str:
    return "sha-256=:" + base64.b64encode(hashlib.sha256(data).digest()).decode() + ":"


def call(method, path, body=None, token=None, idem_key=None, with_idem=True, headers=None, base=GW, timeout=30):
    hdrs = dict(headers or {})
    data = None
    if body is not None:
        data = json.dumps(body, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
        hdrs.setdefault("Content-Type", "application/json")
    if with_idem and method in ("POST", "PUT", "PATCH"):
        hdrs["Idempotency-Key"] = idem_key or uuid.uuid4().hex
        if data is not None and "Content-Digest" not in hdrs:
            hdrs["Content-Digest"] = digest(data)
    if token:
        hdrs["Authorization"] = "Bearer " + token
    resp = requests.request(method, base + path, data=data, headers=hdrs, timeout=timeout)
    try:
        payload = resp.json()
    except Exception:
        payload = None
    return resp.status_code, payload, resp.text


def ok(status, payload):
    return status == 200 and isinstance(payload, dict) and payload.get("code") == "OK"


def wait_until(fn, timeout=30, interval=1.0):
    deadline = time.time() + timeout
    last = None
    while time.time() < deadline:
        last = fn()
        if last:
            return last
        time.sleep(interval)
    return last


def utc_fmt(dt):
    return dt.strftime("%Y-%m-%dT%H:%M:%SZ")


def login(email):
    status, payload, text = call("POST", "/auth/login", {"email": email, "password": SEED_PASSWORD}, with_idem=False)
    if not ok(status, payload):
        raise RuntimeError(f"登录失败 {email}: {status} {text[:200]}")
    return payload["data"]["accessToken"]


def create_event(token, title_prefix, stock, price="100.00", ticket_name="标准票"):
    now = datetime.now(timezone.utc).replace(microsecond=0, tzinfo=None)
    start = now + timedelta(days=6)
    end = start + timedelta(hours=3)
    body = {
        "title": f"{title_prefix}{uuid.uuid4().hex[:6]}",
        "description": "阶段 2 端到端验收活动",
        "categoryCode": "MUSIC",
        "coverObjectKey": "event/event-music-festival.jpg",
        "startTime": utc_fmt(start),
        "endTime": utc_fmt(end),
        "venueName": "阶段2测试场馆",
        "address": "上海市测试路 1 号",
        "cityCode": "310000",
        "saleStartTime": utc_fmt(now - timedelta(hours=1)),
        "saleEndTime": utc_fmt(start - timedelta(hours=1)),
    }
    status, payload, text = call("POST", "/api/catalog/organizer/events", body, token)
    if not ok(status, payload):
        raise RuntimeError(f"创建活动失败: {status} {text[:200]}")
    event_id = payload["data"]["id"]
    tt_body = {
        "name": ticket_name,
        "description": "验收票档",
        "priceAmount": price,
        "totalStock": stock,
        "minPerOrder": 1,
        "maxPerOrder": 4,
        "saleStartTime": utc_fmt(now - timedelta(hours=1)),
        "saleEndTime": utc_fmt(start - timedelta(hours=1)),
    }
    status, payload, text = call("POST", f"/api/ticketing/organizer/events/{event_id}/ticket-types", tt_body, token)
    if not ok(status, payload):
        raise RuntimeError(f"创建票档失败: {status} {text[:200]}")
    ticket_type_id = payload["data"]["id"]
    status, payload, text = call("POST", f"/api/catalog/organizer/events/{event_id}/publish", None, token)
    if not ok(status, payload):
        raise RuntimeError(f"发布活动失败: {status} {text[:200]}")
    # 等待 ticketing 消费 catalog.event.published 更新售卖投影（非必需但消除竞态）
    wait_until(lambda: ok(*call("GET", f"/api/ticketing/events/{event_id}/ticket-types")[:2]), timeout=10)
    return event_id, ticket_type_id


def ticket_type_remaining(event_id, ticket_type_id):
    status, payload, _ = call("GET", f"/api/ticketing/events/{event_id}/ticket-types")
    if not ok(status, payload):
        return None
    for item in payload["data"]:
        if item["id"] == ticket_type_id:
            return item.get("remainingStock")
    return None


def ticket_type_list(event_id):
    status, payload, _ = call("GET", f"/api/ticketing/events/{event_id}/ticket-types")
    return payload["data"] if ok(status, payload) else None


def order_detail(token, order_id):
    status, payload, _ = call("GET", f"/api/order/orders/{order_id}", token=token)
    return payload["data"] if ok(status, payload) else None


def order_tickets(token, order_id):
    status, payload, _ = call("GET", f"/api/ticketing/orders/{order_id}/tickets", token=token)
    return payload["data"] if ok(status, payload) else []


def notifications(token):
    status, payload, _ = call("GET", "/api/notification/notifications?limit=50", token=token)
    return payload["data"]["items"] if ok(status, payload) else []


def create_order(token, event_id, ticket_type_id, quantity=1, voucher_code=None, idem_key=None):
    body = {"eventId": event_id, "items": [{"ticketTypeId": ticket_type_id, "quantity": quantity}]}
    if voucher_code:
        body["voucherCode"] = voucher_code
    status, payload, text = call("POST", "/api/order/orders", body, token, idem_key=idem_key)
    return status, payload, text


def pay_order(token, order_id, channel="WECHAT", idem_key=None):
    return call("POST", f"/api/order/orders/{order_id}/pay", {"channel": channel}, token, idem_key=idem_key)


def mock_notify(token, payment_no, outcome, event_id=None):
    body = {"outcome": outcome}
    if event_id:
        body["eventId"] = event_id
    return call("POST", f"/api/payment/dev/mock/payments/{payment_no}/notify", body, token)


def pay_success(token, order_id, channel="WECHAT", event_id=None):
    status, payload, text = pay_order(token, order_id, channel)
    if not ok(status, payload):
        raise RuntimeError(f"发起支付失败: {status} {text[:200]}")
    payment_no = payload["data"]["paymentNo"]
    status, payload, text = mock_notify(token, payment_no, "SUCCESS", event_id)
    if not ok(status, payload):
        raise RuntimeError(f"模拟支付通知失败: {status} {text[:200]}")
    wait_until(lambda: (order_detail(token, order_id) or {}).get("orderStatus") == "PAID", timeout=15)
    return payment_no


def main():
    global passed, failed
    passed = 0
    failed = []
    print("== 1. 准备：登录种子用户、主办方收款账户与 webhook 验签 ==")
    tokens = {}
    for email in SEED_EMAILS:
        tokens[email] = login(email)
    org_token = tokens["linxiao@example.com"]
    user2_token = tokens["chenyu@example.com"]

    status, payload, _ = call(
        "POST", "/api/catalog/organizer/me/payout-account/onboarding", {"provider": "WECHAT"}, org_token
    )
    check(ok(status, payload), "主办方收款账户开通（Mock ACTIVE）", f"status={status} {payload}")

    status, payload, _ = call(
        "POST", "/api/payment/webhooks/wechat", {}, headers={"X-Mock-Signature": "bad-signature"}, with_idem=False
    )
    check(status == 401 and isinstance(payload, dict) and payload.get("code") == "PAYMENT_SIGNATURE_INVALID",
          "支付回调验签失败拒绝（经网关白名单）", f"status={status} {payload}")

    print("== 2. 主办方创建活动、配置票档并发布 ==")
    event1, tt1 = create_event(org_token, "阶段2主验收活动", stock=5, price="100.00")
    remaining = ticket_type_remaining(event1, tt1)
    check(remaining == 5, "活动发布后票档可售余量 5", f"remaining={remaining}")

    status, payload, _ = call("POST", f"/api/catalog/organizer/events/{event1}/publish", None, org_token)
    check(status == 409, "重复发布草稿外状态被拒绝", f"status={status} {payload}")

    print("== 3. 优惠码校验 ==")
    status, payload, _ = call("POST", "/api/order/vouchers/validate",
                              {"code": "EVENT20", "eventId": event1, "amount": "100.00"}, org_token)
    check(ok(status, payload) and payload["data"]["valid"] is True
          and str(payload["data"]["discountAmount"]) == "20.00", "EVENT20 校验有效且减 20",
          f"status={status} {payload}")
    status, payload, _ = call("POST", "/api/order/vouchers/validate",
                              {"code": "NOTEXIST", "eventId": event1, "amount": "100.00"}, org_token)
    check(ok(status, payload) and payload["data"]["valid"] is False, "不存在优惠码返回不可用", f"{payload}")
    status, payload, _ = call("POST", "/api/order/vouchers/validate",
                              {"code": "EVENT20", "eventId": event1, "amount": "50.00"}, org_token)
    check(ok(status, payload) and payload["data"]["valid"] is False, "未达门槛优惠码不可用", f"{payload}")

    print("== 4. 下单幂等、优惠码锁定与支付单幂等 ==")
    idem_create = uuid.uuid4().hex
    status, payload, text = create_order(org_token, event1, tt1, quantity=1, voucher_code="EVENT20",
                                         idem_key=idem_create)
    check(ok(status, payload) and payload["data"]["orderStatus"] == "PENDING_PAYMENT"
          and str(payload["data"]["payableAmount"]) == "80.00" and payload["data"]["canPay"] is True,
          "下单成功锁定库存与优惠码（应付 80）", f"status={status} {text[:200]}")
    order1 = payload["data"]["id"]
    status, payload2, _ = create_order(org_token, event1, tt1, quantity=1, voucher_code="EVENT20",
                                       idem_key=idem_create)
    check(ok(status, payload2) and payload2["data"]["id"] == order1, "相同 Idempotency-Key 返回同一订单",
          f"status={status}")
    remaining = ticket_type_remaining(event1, tt1)
    check(remaining == 4, "下单后剩余库存 4（锁 1）", f"remaining={remaining}")

    idem_pay = uuid.uuid4().hex
    status, payload, text = pay_order(org_token, order1, "WECHAT", idem_pay)
    check(ok(status, payload) and payload["data"]["paymentStatus"] == "PROCESSING"
          and payload["data"]["mock"] is True and payload["data"]["paymentNo"],
          "发起支付返回 Mock 调起参数", f"status={status} {text[:200]}")
    payment1 = payload["data"]["paymentNo"]
    status, payload2, _ = pay_order(org_token, order1, "WECHAT", idem_pay)
    check(ok(status, payload2) and payload2["data"]["paymentNo"] == payment1,
          "相同支付幂等键返回同一支付单", f"status={status}")

    print("== 5. 支付通知重复/乱序与出票 ==")
    dup_event_id = "dup-" + uuid.uuid4().hex
    status, payload, text = mock_notify(org_token, payment1, "SUCCESS", dup_event_id)
    check(ok(status, payload) and payload["data"]["httpStatus"] == 200, "Mock 成功通知首次处理成功",
          f"status={status} {text[:200]}")
    check(wait_until(lambda: (order_detail(org_token, order1) or {}).get("orderStatus") == "PAID", 15),
          "支付成功后订单变为 PAID")
    tickets1 = wait_until(lambda: order_tickets(org_token, order1), 15) or []
    check(len(tickets1) == 1 and tickets1[0]["ticketStatus"] == "VALID"
          and tickets1[0]["ticketCode"].startswith("EB1."), "支付成功出票 1 张且含 EB1 签名票码",
          f"tickets={tickets1[:1]}")
    status, payload, _ = mock_notify(org_token, payment1, "SUCCESS", dup_event_id)
    check(ok(status, payload), "重复通知（同 provider_event_id）幂等返回成功")
    time.sleep(2)
    check(len(order_tickets(org_token, order1)) == 1, "重复通知不重复出票")
    status, payload, _ = mock_notify(org_token, payment1, "FAIL")
    check(ok(status, payload), "支付成功后迟到失败通知被接收")
    time.sleep(1)
    detail = order_detail(org_token, order1)
    check(detail and detail["orderStatus"] == "PAID", "迟到失败通知不回退已支付状态", f"{detail and detail['orderStatus']}")
    notes = notifications(org_token)
    types = {n["notificationType"] for n in notes}
    check("ORDER_PAID" in types and "TICKET_ISSUED" in types, "支付成功通知 ORDER_PAID/TICKET_ISSUED 已生成",
          f"types={types}")
    remaining = ticket_type_remaining(event1, tt1)
    check(remaining == 4, "支付后剩余库存仍为 4（已售 1）", f"remaining={remaining}")

    print("== 6. 退款 Saga 成功：票券作废、库存回库、优惠码退回与库存回流通知 ==")
    status, payload, _ = call("PUT", f"/api/subscription/subscriptions/EVENT/{event1}", None, user2_token)
    sub_id = payload["data"]["id"] if ok(status, payload) else None
    status, payload, text = call("PATCH", f"/api/subscription/subscriptions/{sub_id}/rules",
                                 {"rules": [{"ruleCode": "STOCK_RETURN", "offsetMinutes": 0, "enabled": True}]},
                                 user2_token)
    check(ok(status, payload), "订阅者开启 STOCK_RETURN 规则", f"status={status} {text[:160]}")
    status, payload, text = call("POST", f"/api/order/dev/orders/{order1}/refund", {"reasonCode": "OPS_REFUND"}, org_token)
    check(ok(status, payload), "运营发起全额退款启动 Saga", f"status={status} {text[:200]}")
    refund_no1 = payload["data"]["refundNo"] if ok(status, payload) else None
    check(wait_until(lambda: (order_detail(org_token, order1) or {}).get("orderStatus") == "REFUNDED", 25),
          "退款成功后订单变为 REFUNDED")
    tickets_refunded = order_tickets(org_token, order1)
    check(tickets_refunded and tickets_refunded[0]["ticketStatus"] == "REFUNDED", "退款后票券作废为 REFUNDED")
    check(wait_until(lambda: ticket_type_remaining(event1, tt1) == 5, 10), "仍在售活动退款后库存回补为 5",
          f"remaining={ticket_type_remaining(event1, tt1)}")
    check(wait_until(lambda: "REFUND_SUCCEEDED" in {n["notificationType"] for n in notifications(org_token)}, 15),
          "退款成功通知 REFUND_SUCCEEDED 已生成")
    check(wait_until(lambda: "STOCK_RETURN" in {n["notificationType"] for n in notifications(user2_token)}, 15),
          "退款回库触发订阅者 STOCK_RETURN 通知")
    status, payload, _ = call("POST", "/api/order/vouchers/validate",
                              {"code": "EVENT20", "eventId": event1, "amount": "100.00"}, org_token)
    check(ok(status, payload) and payload["data"]["valid"] is True, "退款后优惠码释放可再次使用", f"{payload}")

    print("== 7. 金额不符、支付失败重试与支付成功推进 ==")
    status, payload, _ = create_order(org_token, event1, tt1)
    order2 = payload["data"]["id"]
    status, payload, _ = pay_order(org_token, order2, "ALIPAY")
    payment2 = payload["data"]["paymentNo"]
    status, payload, _ = mock_notify(org_token, payment2, "AMOUNT_MISMATCH")
    check(ok(status, payload), "金额不符通知被接收并记录")
    time.sleep(1)
    check(order_detail(org_token, order2)["orderStatus"] == "PENDING_PAYMENT", "金额不符不推进订单为已支付")
    status, payload, _ = mock_notify(org_token, payment2, "FAIL")
    time.sleep(1)
    detail = order_detail(org_token, order2)
    check(detail["orderStatus"] == "PENDING_PAYMENT" and detail["canPay"] is True, "支付失败不关闭订单，仍可支付")
    status, payload, _ = pay_order(org_token, order2, "ALIPAY")
    check(ok(status, payload) and payload["data"]["paymentNo"] != payment2, "支付失败后可用新支付单重试")
    payment2b = payload["data"]["paymentNo"]
    status, payload, _ = mock_notify(org_token, payment2b, "SUCCESS")
    check(wait_until(lambda: order_detail(org_token, order2)["orderStatus"] == "PAID", 15), "重试支付成功推进订单")
    check(wait_until(lambda: len(order_tickets(org_token, order2)) == 1, 15), "重试支付成功仅出票 1 张")

    print("== 8. 用户取消订单与超时关单释放库存 ==")
    event2, tt2 = create_event(org_token, "阶段2取消与超时活动", stock=3, price="50.00")
    status, payload, _ = create_order(org_token, event2, tt2)
    order3 = payload["data"]["id"]
    check(ticket_type_remaining(event2, tt2) == 2, "取消前剩余库存 2")
    status, payload, text = call("POST", f"/api/order/orders/{order3}/cancel", None, org_token)
    check(ok(status, payload) and payload["data"]["orderStatus"] == "CLOSED"
          and payload["data"]["closeReason"] == "USER_CANCEL", "用户取消订单 CLOSED/USER_CANCEL",
          f"status={status} {text[:200]}")
    check(wait_until(lambda: ticket_type_remaining(event2, tt2) == 3, 10), "取消订单后库存恢复为 3")
    status, payload, _ = pay_order(org_token, order3, "WECHAT")
    check(status == 409, "已取消订单不可支付", f"status={status} {payload}")

    status, payload, _ = create_order(org_token, event2, tt2)
    order4 = payload["data"]["id"]
    check(ticket_type_remaining(event2, tt2) == 2, "超时前剩余库存 2")
    status, payload, text = call("POST", f"/api/order/dev/orders/{order4}/force-expire", None, org_token)
    check(ok(status, payload), "开发接口将订单置为支付过期", f"status={status} {text[:160]}")
    status, payload, _ = call("POST", "/api/order/dev/jobs/run", None, org_token)
    check(ok(status, payload), "触发订单定时任务")
    check(wait_until(lambda: (order_detail(org_token, order4) or {}).get("orderStatus") == "CLOSED", 10),
          "超时订单扫描关单 CLOSED")
    detail4 = order_detail(org_token, order4)
    check(detail4["closeReason"] == "PAY_TIMEOUT", "超时关单原因 PAY_TIMEOUT", f"{detail4['closeReason']}")
    check(wait_until(lambda: ticket_type_remaining(event2, tt2) == 3, 10), "超时关单释放库存为 3")

    print("== 9. 退款失败 Saga 补偿与重新发起 ==")
    status, payload, _ = create_order(org_token, event1, tt1)
    order5 = payload["data"]["id"]
    pay_success(org_token, order5)
    status, payload, _ = call("POST", "/api/payment/dev/mock/refund-behaviors",
                              {"orderId": order5, "mode": "ALWAYS_FAIL"}, org_token)
    check(ok(status, payload), "设置订单 Mock 退款始终失败")
    status, payload, _ = call("POST", f"/api/order/dev/orders/{order5}/refund", {"reasonCode": "OPS_REFUND"}, org_token)
    check(ok(status, payload), "退款失败场景 Saga 启动")
    check(wait_until(lambda: "REFUND_FAILED" in {n["notificationType"] for n in notifications(org_token)}, 20),
          "退款失败后生成 REFUND_FAILED 通知")
    check(wait_until(lambda: (order_detail(org_token, order5) or {}).get("orderStatus") == "PAID", 15),
          "退款失败补偿后订单回退为 PAID", f"{order_detail(org_token, order5) and order_detail(org_token, order5)['orderStatus']}")
    status, payload, _ = call("POST", "/api/payment/dev/mock/refund-behaviors",
                              {"orderId": order5, "mode": "SUCCEED"}, org_token)
    check(ok(status, payload), "退款行为改为立即成功")
    status, payload, _ = call("POST", f"/api/order/dev/orders/{order5}/refund", {"reasonCode": "OPS_REFUND"}, org_token)
    check(ok(status, payload), "重新发起退款")
    check(wait_until(lambda: (order_detail(org_token, order5) or {}).get("orderStatus") == "REFUNDED", 25),
          "重新发起退款成功 REFUNDED")

    print("== 10. 库存=1 并发抢票零超卖 ==")
    event3, tt3 = create_event(org_token, "阶段2并发抢票活动", stock=1, price="20.00")
    user_tokens = list(tokens.values())
    def concurrent_create(tok):
        return create_order(tok, event3, tt3)
    with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
        results = list(pool.map(concurrent_create, user_tokens[:5]))
    success_orders = [p["data"]["id"] for s, p, _ in results if ok(s, p)]
    conflict_count = sum(1 for s, p, _ in results if s == 409)
    check(len(success_orders) == 1 and conflict_count == 4, "5 并发抢 1 张：仅 1 单成功、4 单 409 售罄",
          f"success={len(success_orders)} conflicts={conflict_count}")
    check(ticket_type_remaining(event3, tt3) == 0, "并发后剩余库存为 0")
    winner_token = None
    winner_order = success_orders[0]
    for tok, (s, p, _) in zip(user_tokens[:5], results):
        if ok(s, p):
            winner_token = tok
    pay_success(winner_token, winner_order)
    check(wait_until(lambda: len(order_tickets(winner_token, winner_order)) == 1, 15), "并发唯一成功订单仅出票 1 张")
    tt3_list = wait_until(lambda: ticket_type_list(event3), 5) or []
    check(tt3_list and tt3_list[0]["saleStatus"] == "SOLD_OUT", "库存=1 售罄后票档状态 SOLD_OUT",
          f"{tt3_list[:1]}")

    print("== 11. 主动查单补偿与晚到支付补预留 ==")
    status, payload, _ = create_order(org_token, event1, tt1)
    order6 = payload["data"]["id"]
    status, payload, _ = pay_order(org_token, order6, "WECHAT")
    payment6 = payload["data"]["paymentNo"]
    status, payload, _ = call("POST", f"/api/payment/dev/mock/payments/{payment6}/state",
                              {"state": "SUCCESS"}, org_token)
    check(ok(status, payload), "设置 Mock 渠道内部支付成功（不发送通知）")
    status, payload, _ = call("POST", "/api/payment/dev/mock/sync", None, org_token)
    check(ok(status, payload), "触发主动查单补偿")
    check(wait_until(lambda: (order_detail(org_token, order6) or {}).get("orderStatus") == "PAID", 15),
          "主动查单补偿推进订单为 PAID")
    check(wait_until(lambda: len(order_tickets(org_token, order6)) == 1, 15), "主动查单补偿后正常出票")

    status, payload, _ = create_order(org_token, event1, tt1)
    order7 = payload["data"]["id"]
    status, payload, _ = pay_order(org_token, order7, "WECHAT")
    payment7 = payload["data"]["paymentNo"]
    call("POST", f"/api/order/dev/orders/{order7}/force-expire", None, org_token)
    call("POST", "/api/order/dev/jobs/run", None, org_token)
    check(wait_until(lambda: (order_detail(org_token, order7) or {}).get("orderStatus") == "CLOSED", 10),
          "支付前订单超时关闭")
    status, payload, _ = mock_notify(org_token, payment7, "SUCCESS")
    check(ok(status, payload), "关单后支付成功通知到达")
    check(wait_until(lambda: (order_detail(org_token, order7) or {}).get("orderStatus") == "PAID", 20),
          "晚到支付补预留成功并恢复订单为 PAID")
    check(wait_until(lambda: len(order_tickets(org_token, order7)) == 1, 15), "晚到支付补预留成功后出票")

    print("== 12. 活动取消（Seata AT 停售 + 关单 + 退款 Saga）与主办方订单 ==")
    event4, tt4 = create_event(org_token, "阶段2活动取消活动", stock=5, price="30.00")
    status, payload, _ = create_order(org_token, event4, tt4)
    order_a = payload["data"]["id"]
    pay_success(org_token, order_a)
    status, payload, _ = create_order(user2_token, event4, tt4)
    order_b = payload["data"]["id"]
    check(order_detail(org_token, order_a)["orderStatus"] == "PAID"
          and order_detail(user2_token, order_b)["orderStatus"] == "PENDING_PAYMENT", "取消前已支付订单与待支付订单就绪")
    status, payload, text = call("POST", f"/api/catalog/organizer/events/{event4}/cancel",
                                 {"reason": "阶段2验收取消"}, org_token)
    check(ok(status, payload) and payload["data"]["eventStatus"] == "CANCELLED", "活动取消接口成功（AT 停售）",
          f"status={status} {text[:200]}")
    check(wait_until(lambda: ticket_type_list(event4) == [], 10), "取消后票档全部停售（公开列表为空）")
    check(wait_until(lambda: (order_detail(org_token, order_a) or {}).get("orderStatus") == "REFUNDED", 25),
          "活动取消后已支付订单自动退款 REFUNDED")
    check(wait_until(lambda: (order_detail(user2_token, order_b) or {}).get("orderStatus") == "CLOSED", 15),
          "活动取消后未支付订单自动关闭 CLOSED")
    detail_b = order_detail(user2_token, order_b)
    check(detail_b["closeReason"] == "EVENT_CANCELLED", "未支付订单关闭原因 EVENT_CANCELLED")
    check(wait_until(lambda: "EVENT_CANCEL" in {n["notificationType"] for n in notifications(org_token)}, 15),
          "活动取消向持票人发送 EVENT_CANCEL 通知")
    status, payload, _ = call("GET", f"/api/order/organizer/events/{event4}/orders", token=org_token)
    check(ok(status, payload) and len(payload["data"]["items"]) >= 2, "主办方查看活动订单列表")
    status, payload, _ = call("GET", f"/api/order/organizer/events/{event4}/orders", token=user2_token)
    check(status == 403, "非主办方查看活动订单返回 403")

    print(f"\n通过 {passed} 项，失败 {len(failed)} 项")
    if failed:
        for item in failed:
            print(" -", item)
        sys.exit(1)


if __name__ == "__main__":
    main()
