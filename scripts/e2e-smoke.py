#!/usr/bin/env python3
"""P0 阶段一接口冒烟验证脚本。

使用网关 http://127.0.0.1:8080 与 MailHog http://127.0.0.1:8025，覆盖：
活动发现/搜索/筛选/详情/主办方/票档、认证全链路（含 MailHog 取码与密码重置即时 401）、
订阅与规则、通知中心、幂等、开发动作模拟产生的 Outbox→RabbitMQ→通知闭环、到期提醒扫描。
运行前确保 6 个后端服务与中间件已启动且已导入种子数据。
"""
import base64
import hashlib
import json
import os
import quopri
import re
import subprocess
import sys
import time
import uuid
from datetime import datetime, timedelta, timezone
from pathlib import Path

import requests

GW = "http://127.0.0.1:8080"
MAILHOG = "http://127.0.0.1:8025"
EVENT1 = "1920000000000000001"
EVENT2 = "1920000000000000002"
EVENT3 = "1920000000000000003"
EVENT9 = "1920000000000000009"
EVENT23 = "1920000000000000023"
ORG1 = "1910000000000000001"
ORG2 = "1910000000000000002"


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
        raise RuntimeError("SEED_DEV_PASSWORD 未配置：请设置环境变量或在 deploy/.env 中配置")
    return value


SEED_PASSWORD = load_seed_password()

passed = 0
failed = []


def check(condition, name, detail=""):
    global passed
    if condition:
        passed += 1
        print(f"PASS {name}")
    else:
        failed.append(f"{name} {detail}".strip())
        print(f"FAIL {name} {detail}".strip()[:600])


def digest(data: bytes) -> str:
    return "sha-256=:" + base64.b64encode(hashlib.sha256(data).digest()).decode() + ":"


def call(method, path, body=None, token=None, idem_key=None, with_idem=True,
         content_digest=None, base=GW, headers=None, timeout=25):
    url = base + path
    hdrs = dict(headers or {})
    data = None
    if body is not None:
        data = json.dumps(body, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
        hdrs["Content-Type"] = "application/json"
    is_auth = path.startswith("/auth/")
    if with_idem and method in ("POST", "PUT", "PATCH") and not is_auth:
        hdrs["Idempotency-Key"] = idem_key if idem_key is not None else uuid.uuid4().hex
        if data is not None:
            hdrs["Content-Digest"] = content_digest if content_digest is not None else digest(data)
    elif content_digest is not None:
        hdrs["Content-Digest"] = content_digest
    if token:
        hdrs["Authorization"] = "Bearer " + token
    resp = requests.request(method, url, data=data, headers=hdrs, timeout=timeout)
    try:
        payload = resp.json()
    except Exception:
        payload = None
    return resp.status_code, payload, resp.text


def ok(status, payload):
    return status == 200 and isinstance(payload, dict) and payload.get("code") == "OK"


def wait_until(fn, timeout=25, interval=1.0):
    deadline = time.time() + timeout
    last = None
    while time.time() < deadline:
        last = fn()
        if last:
            return last
        time.sleep(interval)
    return last


def decode_mail_body(item):
    body = item.get("Content", {}).get("Body", "")
    headers = {k.lower(): v for k, v in item.get("Content", {}).get("Headers", {}).items()}
    encoding = (headers.get("content-transfer-encoding") or [""])[0].lower()
    if encoding == "base64":
        try:
            body = base64.b64decode(body).decode("utf-8", "ignore")
        except Exception:
            pass
    elif encoding == "quoted-printable":
        try:
            body = quopri.decodestring(body.encode()).decode("utf-8", "ignore")
        except Exception:
            pass
    return body


def mail_code(to_email, since_ts=None):
    resp = requests.get(MAILHOG + "/api/v2/messages?limit=200", timeout=10)
    if resp.status_code != 200:
        return None
    items = resp.json().get("items", [])
    for item in items:
        to = item.get("Content", {}).get("Headers", {}).get("To", [])
        joined = ",".join(to) if isinstance(to, list) else str(to)
        if to_email not in joined:
            continue
        created = item.get("Created", "")
        body = decode_mail_body(item)
        match = re.search(r"(?<!\d)(\d{6})(?!\d)", body)
        if match:
            return match.group(1)
    return None


def register_and_verify(email, display_name):
    status, payload, text = call("POST", "/auth/register", {
        "displayName": display_name, "email": email,
        "password": "TestPassw0rd1", "confirmPassword": "TestPassw0rd1"}, with_idem=False)
    check(ok(status, payload), "注册新用户成功", f"status={status} body={text[:200]}")
    code = wait_until(lambda: mail_code(email), timeout=15)
    check(bool(code and len(code) == 6), "MailHog 收到 6 位注册验证码", f"code={code}")
    status, payload, text = call("POST", "/auth/email-verifications/verify",
                                 {"email": email, "code": code}, with_idem=False)
    check(ok(status, payload) and payload["data"].get("accessToken"), "验证码校验并自动登录",
          f"status={status} body={text[:200]}")
    return payload["data"] if ok(status, payload) else None


def main():
    print("== 1. 公开发现/搜索/筛选/详情/主办方/票档 ==")
    status, payload, text = call("GET", "/api/catalog/events?limit=5")
    check(ok(status, payload) and payload["data"]["total"] == 20 and len(payload["data"]["items"]) == 5
          and payload["data"]["hasMore"] is True, "公开活动列表分页与总数", f"status={status} {text[:200]}")
    cursor = payload["data"]["nextCursor"]
    status, payload2, _ = call("GET", f"/api/catalog/events?limit=5&cursor={cursor}")
    first_ids = {item["id"] for item in payload["data"]["items"]}
    second_ids = {item["id"] for item in payload2["data"]["items"]}
    check(ok(status, payload2) and not (first_ids & second_ids), "游标分页无重复")

    status, payload, _ = call("GET", "/api/catalog/events?city=310000&limit=20")
    items = payload["data"]["items"] if ok(status, payload) else []
    check(ok(status, payload) and payload["data"]["total"] == 6
          and all(i["cityCode"] == "310000" for i in items), "城市筛选", f"total={payload.get('data', {}).get('total')}")

    status, payload, _ = call("GET", "/api/catalog/events?category=MUSIC&limit=20")
    check(ok(status, payload) and payload["data"]["total"] == 5, "分类筛选（音乐 5 场）",
          f"total={payload.get('data', {}).get('total')}")

    status, payload, _ = call("GET", "/api/catalog/events?q=%E9%9F%B3%E4%B9%90&limit=20")
    ids = {i["id"] for i in payload["data"]["items"]} if ok(status, payload) else set()
    check(ok(status, payload) and EVENT1 in ids and payload["data"]["total"] >= 2, "关键词全文检索（音乐）",
          f"ids={ids}")

    status, payload, _ = call("GET", "/api/catalog/events?q=%E5%BC%80%E6%BA%90&limit=20")
    ids = {i["id"] for i in payload["data"]["items"]} if ok(status, payload) else set()
    check(ok(status, payload) and "1920000000000000011" in ids,
          "关键词匹配主办方名（开源城市技术社区）", f"ids={ids}")

    status, payload, _ = call("GET", "/api/catalog/events?q=%E7%AF%AE&limit=20")
    ids = {i["id"] for i in payload["data"]["items"]} if ok(status, payload) else set()
    check(ok(status, payload) and "1920000000000000007" in ids, "单字关键词前缀兜底（篮）", f"ids={ids}")

    status, payload, _ = call("GET", "/api/catalog/events?scope=past&limit=20")
    check(ok(status, payload) and payload["data"]["total"] == 2
          and all(i["eventStatus"] == "ENDED" for i in payload["data"]["items"]), "往期活动列表")

    status, payload, _ = call("GET", "/api/catalog/events?city=310000&minPrice=100&maxPrice=150&limit=20")
    check(ok(status, payload) and payload["data"]["total"] == 1
          and payload["data"]["items"][0]["id"] == EVENT1, "价格区间筛选", f"data={payload.get('data')}")

    status, payload, _ = call("GET", f"/api/catalog/events/{EVENT1}")
    data = payload["data"] if ok(status, payload) else {}
    check(ok(status, payload) and data.get("priceAvailable") is True and len(data.get("ticketTypes", [])) == 3
          and str(data.get("priceMin")) == "128.00" and data.get("organizer", {}).get("name") == "江岸现场音乐社"
          and bool(data.get("coverUrl")), "活动详情含真实票档摘要与价格区间", f"status={status} body={str(data)[:300]}")

    status, payload, _ = call("GET", "/api/catalog/events/1920000000000000024")
    check(ok(status, payload) and payload["data"]["eventStatus"] == "CANCELLED"
          and bool(payload["data"].get("cancelReason")), "已取消活动详情状态与原因")

    status, payload, _ = call("GET", "/api/catalog/events/999999999999999999")
    check(status == 404 and payload["code"] == "CATALOG_EVENT_NOT_FOUND", "不存在的活动返回 404")

    status, payload, _ = call("GET", f"/api/catalog/organizers/{ORG1}")
    check(ok(status, payload) and payload["data"]["name"] == "江岸现场音乐社"
          and payload["data"]["eventCount"] == 5, "主办方主页资料与活动数",
          f"data={payload.get('data')}")
    status, payload, _ = call("GET", f"/api/catalog/organizers/{ORG1}/events?limit=20")
    check(ok(status, payload) and payload["data"]["total"] == 5, "主办方活动列表")

    status, payload, _ = call("GET", f"/api/ticketing/events/{EVENT1}/ticket-types")
    statuses = {t["saleStatus"] for t in payload["data"]} if ok(status, payload) else set()
    check(ok(status, payload) and len(payload["data"]) == 3 and "SOLD_OUT" in statuses and "ON_SALE" in statuses,
          "票档只读列表与售卖状态", f"data={payload.get('data')}")
    status, payload, _ = call("GET", f"/api/ticketing/events/{EVENT2}/ticket-types")
    check(ok(status, payload) and all(t["saleStatus"] == "NOT_ON_SALE" for t in payload["data"]),
          "未开售票档状态 NOT_ON_SALE")

    print("== 2. 认证、验证码、会话与密码重置 ==")
    status, payload, text = call("POST", "/auth/login",
                                 {"email": "linxiao@example.com", "password": SEED_PASSWORD}, with_idem=False)
    check(ok(status, payload) and payload["data"]["user"]["displayName"] == "林晓"
          and payload["data"]["user"]["onboardingCompleted"] is True, "种子用户登录成功",
          f"status={status} body={text[:200]}")
    user1_tokens = payload["data"]

    status, payload, _ = call("POST", "/auth/login",
                              {"email": "linxiao@example.com", "password": "WrongPass1"}, with_idem=False)
    check(status == 401 and payload["code"] == "AUTH_INVALID_CREDENTIALS", "错误密码统一 401")
    status, payload, _ = call("POST", "/auth/login",
                              {"email": "notexist@example.com", "password": "WrongPass1"}, with_idem=False)
    check(status == 401 and payload["code"] == "AUTH_INVALID_CREDENTIALS", "不存在账号不泄露信息")

    status, payload, _ = call("GET", "/api/user/users/me")
    check(status == 401 and payload["code"] == "UNAUTHORIZED", "无 token 访问受保护接口 401")
    status, payload, _ = call("GET", "/api/user/users/me", headers={"X-User-Id": "1900000000000000001"})
    check(status == 401, "伪造 X-User-Id 无法通过鉴权")

    ts = int(time.time())
    email = f"e2e_{ts}@example.com"
    new_tokens = register_and_verify(email, "端到端测试")
    if new_tokens:
        new_access = new_tokens["accessToken"]
        new_refresh = new_tokens["refreshToken"]
        status, payload, _ = call("GET", "/api/user/users/me", token=new_access)
        check(ok(status, payload) and payload["data"]["onboardingCompleted"] is False
              and payload["data"]["emailVerified"] is True, "新用户资料与未完成引导标记")

        key = uuid.uuid4().hex
        status, payload, text = call("PATCH", "/api/user/users/me",
                                     {"displayName": "端到端改", "onboardingCompleted": True,
                                      "cityCode": "310000", "countryCode": "CN"}, token=new_access, idem_key=key)
        check(ok(status, payload) and payload["data"]["cityName"] == "上海"
              and payload["data"]["onboardingCompleted"] is True, "更新资料与引导完成",
              f"status={status} body={text[:200]}")
        status, payload, _ = call("PUT", "/api/user/users/me/interests",
                                  {"categoryCodes": ["MUSIC", "ART"]}, token=new_access)
        check(ok(status, payload) and payload["data"]["interests"] == ["MUSIC", "ART"], "保存兴趣（跳过引导 2 项）")
        status, payload, _ = call("PUT", "/api/user/users/me/interests",
                                  {"categoryCodes": ["MUSIC", "ART", "DESIGN", "FOOD"]}, token=new_access)
        check(status == 400 and payload["code"] == "VALIDATION_ERROR", "兴趣超过 3 个被拒绝")

        status, payload, _ = call("PATCH", "/api/user/users/me", {"bio": "改体测试"},
                                  token=new_access, idem_key=key)
        check(status == 422 and payload["code"] == "IDEMPOTENCY_PAYLOAD_MISMATCH",
              "同幂等键不同请求体返回 422", f"status={status} body={payload}")
        status, payload, _ = call("POST", "/api/notification/notifications/read-all", token=new_access,
                                  with_idem=False)
        check(status == 400 and payload["code"] == "IDEMPOTENCY_BAD_REQUEST", "业务写接口缺少幂等键返回 400")

        status, payload, _ = call("POST", "/auth/email-verifications", {"email": email}, with_idem=False)
        check(status == 200, "重发验证码接口总是 200")

        status, payload, text = call("POST", "/auth/refresh", {"refreshToken": new_refresh}, with_idem=False)
        check(ok(status, payload), "refresh 轮换成功", f"status={status} body={text[:200]}")
        rotated = payload["data"] if ok(status, payload) else None
        if rotated:
            status, payload, _ = call("POST", "/auth/refresh", {"refreshToken": new_refresh}, with_idem=False)
            check(status == 401 and payload["code"] == "AUTH_INVALID_TOKEN", "旧 refresh 立即失效")
            status, payload, _ = call("POST", "/auth/logout", token=rotated["accessToken"], with_idem=False)
            check(status == 200, "登出成功")
            status, payload, _ = call("GET", "/api/user/users/me", token=rotated["accessToken"])
            check(status == 401 and payload["code"] == "UNAUTHORIZED", "登出后旧 access token 立即 401")
            new_refresh = rotated["refreshToken"]

        status, payload, _ = call("POST", "/auth/login",
                                  {"email": email, "password": "TestPassw0rd1"}, with_idem=False)
        old_access = payload["data"]["accessToken"] if ok(status, payload) else None
        old_refresh = payload["data"]["refreshToken"] if ok(status, payload) else None
        status, payload, _ = call("POST", "/auth/password-reset/request", {"email": email}, with_idem=False)
        check(status == 200, "请求重置密码验证码返回 200")
        reset_code = wait_until(lambda: mail_code(email), timeout=15)
        check(bool(reset_code), "MailHog 收到重置验证码", f"code={reset_code}")
        status, payload, text = call("POST", "/auth/password-reset/confirm",
                                     {"email": email, "code": reset_code, "newPassword": "NewPassw0rd456"},
                                     with_idem=False)
        check(status == 200, "重置密码成功", f"status={status} body={text[:200]}")
        if old_access:
            status, payload, _ = call("GET", "/api/user/users/me", token=old_access)
            check(status == 401, "密码重置后旧 access token 立即 401")
        if old_refresh:
            status, payload, _ = call("POST", "/auth/refresh", {"refreshToken": old_refresh}, with_idem=False)
            check(status == 401, "密码重置后旧 refresh token 立即失效")
        status, payload, _ = call("POST", "/auth/login",
                                  {"email": email, "password": "TestPassw0rd1"}, with_idem=False)
        check(status == 401, "旧密码不可登录")
        status, payload, _ = call("POST", "/auth/login",
                                  {"email": email, "password": "NewPassw0rd456"}, with_idem=False)
        check(ok(status, payload), "新密码可登录")
        new_access = payload["data"]["accessToken"] if ok(status, payload) else None

    print("== 3. 订阅、规则与提醒任务 ==")
    token1 = user1_tokens["accessToken"]
    status, payload, _ = call("GET", f"/api/subscription/subscriptions/status?targetType=EVENT&targetId={EVENT2}",
                              token=token1)
    check(ok(status, payload) and payload["data"]["subscribed"] is True
          and payload["data"]["subscriptionId"] == "1950000000000000002"
          and len(payload["data"]["rules"]) == 6, "种子活动订阅状态与默认规则",
          f"data={payload.get('data')}")

    sub_key = uuid.uuid4().hex
    status, payload, text = call("PUT", f"/api/subscription/subscriptions/EVENT/{EVENT3}", token=token1,
                                  idem_key=sub_key)
    check(ok(status, payload) and payload["data"]["target"]["title"] == "滨江日落独立民谣夜",
          "订阅活动并补齐目标快照", f"status={status} body={text[:250]}")
    sub3_id = payload["data"]["id"] if ok(status, payload) else None
    status, payload, _ = call("PUT", f"/api/subscription/subscriptions/EVENT/{EVENT3}", token=token1,
                              idem_key=sub_key)
    check(ok(status, payload) and payload["data"]["id"] == sub3_id, "同幂等键重放返回首次订阅结果")
    status, payload, _ = call("PUT", f"/api/subscription/subscriptions/EVENT/{EVENT3}", token=token1)
    check(ok(status, payload) and payload["data"]["id"] == sub3_id, "重复订阅业务幂等")

    status, payload, text = call("GET", "/api/subscription/subscriptions?targetType=EVENT", token=token1)
    titles = [s.get("target", {}).get("title") for s in payload["data"]["items"]] if ok(status, payload) else []
    check(ok(status, payload) and "滨江日落独立民谣夜" in titles and "河岸爵士之夜" in titles,
          "我的订阅列表与目标快照补齐", f"titles={titles} body={text[:200]}")

    if sub3_id:
        status, payload, _ = call("PATCH", f"/api/subscription/subscriptions/{sub3_id}/rules", {
            "rules": [{"ruleCode": "EVENT_CANCEL", "offsetMinutes": 0, "enabled": False}]}, token=token1)
        check(status == 409 and payload["code"] == "SUBSCRIPTION_RULE_MANDATORY", "必开规则不可关闭 409")
        status, payload, text = call("PATCH", f"/api/subscription/subscriptions/{sub3_id}/rules", {
            "rules": [{"ruleCode": "EVENT_REMIND", "offsetMinutes": 1440, "enabled": True}]}, token=token1)
        enabled_1440 = [r for r in payload["data"]["rules"] if r["ruleCode"] == "EVENT_REMIND"
                        and r["offsetMinutes"] == 1440] if ok(status, payload) else []
        check(ok(status, payload) and enabled_1440 and enabled_1440[0]["enabled"] is True,
              "开启开始前 1 天提醒规则", f"status={status} body={text[:250]}")

    status, payload, _ = call("DELETE", f"/api/subscription/subscriptions/EVENT/{EVENT3}", token=token1)
    check(status == 200, "取消订阅成功")
    status, payload, _ = call("DELETE", f"/api/subscription/subscriptions/EVENT/{EVENT3}", token=token1)
    check(status == 200, "重复取消订阅幂等")
    status, payload, _ = call("GET", f"/api/subscription/subscriptions/status?targetType=EVENT&targetId={EVENT3}",
                              token=token1)
    check(ok(status, payload) and payload["data"]["subscribed"] is False, "取消后状态为未订阅")
    status, payload, _ = call("PUT", f"/api/subscription/subscriptions/EVENT/{EVENT3}", token=token1)
    check(ok(status, payload) and payload["data"]["subscriptionStatus"] == "ACTIVE", "取消后可重新订阅")

    status, payload, _ = call("PUT", "/api/subscription/subscriptions/EVENT/999999999999999999", token=token1)
    check(status == 404 and payload["code"] == "SUBSCRIPTION_TARGET_NOT_FOUND", "订阅不存在目标 404")
    status, payload, _ = call("PUT", f"/api/subscription/subscriptions/EVENT/{EVENT23}", token=token1)
    check(status == 409 and payload["code"] == "SUBSCRIPTION_TARGET_UNAVAILABLE", "已取消活动不可订阅 409")
    status, payload, _ = call("PUT", "/api/subscription/subscriptions/UNKNOWN/123", token=token1)
    check(status == 400, "非法 targetType 返回 400")
    status, payload, _ = call("PUT", f"/api/subscription/subscriptions/ORGANIZER/{ORG2}", token=token1)
    check(ok(status, payload) and payload["data"]["target"]["title"] == "微光当代艺术空间",
          "订阅主办方成功")
    status, payload, _ = call("GET", f"/api/subscription/organizers/{ORG1}/subscriber-count")
    check(ok(status, payload) and payload["data"]["count"] >= 1, "主办方订阅者数公开统计",
          f"data={payload.get('data')}")

    print("== 4. 通知中心与幂等 ==")
    status, payload, _ = call("GET", "/api/notification/notifications?limit=2", token=token1)
    check(ok(status, payload) and len(payload["data"]["items"]) == 2 and payload["data"]["hasMore"] is True
          and payload["data"]["unreadCount"] >= 2, "通知游标分页与未读数",
          f"data={payload.get('data')}")
    if ok(status, payload):
        notif_cursor = payload["data"]["nextCursor"]
        status, payload2, _ = call("GET", f"/api/notification/notifications?limit=2&cursor={notif_cursor}",
                                   token=token1)
        p1_ids = [i["id"] for i in payload["data"]["items"]]
        p2_ids = [i["id"] for i in (payload2 or {}).get("data", {}).get("items", [])]
        check(ok(status, payload2) and not (set(p1_ids) & set(p2_ids)), "通知翻页无重复",
              f"status={status} cursor={notif_cursor} p1={p1_ids} p2={p2_ids} body={str(payload2)[:200]}")

    status, payload, text = call("GET", "/api/notification/notifications?limit=50", token=token1)
    all_notifs = payload["data"]["items"] if ok(status, payload) else []
    unread = [n for n in all_notifs if n.get("read") is False]
    check(ok(status, payload) and len(unread) >= 1, "存在未读种子通知", f"body={text[:200]}")
    if unread:
        target_notif = unread[0]
        key = uuid.uuid4().hex
        status, payload, _ = call("POST", f"/api/notification/notifications/{target_notif['id']}/read",
                                  token=token1, idem_key=key)
        check(status == 200, "单条通知标记已读")
        status, payload, _ = call("POST", f"/api/notification/notifications/{target_notif['id']}/read",
                                  token=token1, idem_key=key)
        check(status == 200, "同幂等键重放标记已读成功")
        status, payload, _ = call("GET", "/api/notification/notifications/unread-count", token=token1)
        check(ok(status, payload) and payload["data"]["unreadCount"] == len(unread) - 1,
              "未读数减少 1", f"data={payload.get('data')} expect={len(unread)-1}")
    status, payload, _ = call("POST", "/api/notification/notifications/1980000000000000004/read", token=token1)
    check(status == 404 and payload["code"] == "NOTIFICATION_NOT_FOUND", "越权标记他人通知 404")
    status, payload, _ = call("POST", "/api/notification/notifications/read-all", token=token1)
    check(ok(status, payload) and isinstance(payload["data"]["updatedCount"], int), "全部已读")
    status, payload, _ = call("GET", "/api/notification/notifications/unread-count", token=token1)
    check(ok(status, payload) and payload["data"]["unreadCount"] == 0, "全部已读后未读数为 0")

    print("== 5. 开发动作模拟 → Outbox/RabbitMQ → 订阅/通知闭环与提醒扫描 ==")
    status, payload, text = call("POST", f"/api/catalog/dev/events/{EVENT1}/simulate",
                                 {"action": "CHANGE"}, token=token1)
    check(status == 200, "模拟活动变更写入 Outbox", f"status={status} body={text[:200]}")
    status, payload, _ = call("GET", f"/api/catalog/events/{EVENT1}")
    check(ok(status, payload) and payload["data"]["eventVersion"] == 2, "活动变更后版本号递增")

    def has_notification(predicate):
        st, pl, _ = call("GET", "/api/notification/notifications?limit=50", token=token1)
        if not ok(st, pl):
            return None
        for item in pl["data"]["items"]:
            if predicate(item):
                return item
        return None

    change_notif = wait_until(lambda: has_notification(
        lambda n: n["notificationType"] == "EVENT_CHANGE"
        and "城市热浪音乐节 2026" in n["title"]
        and "活动信息已更新" in n["content"]), timeout=25)
    check(change_notif is not None, "MQ 事件驱动生成活动变更通知",
          f"notif={change_notif}")
    if change_notif:
        check(change_notif.get("routePath") == f"/events/{EVENT1}", "通知携带应用内跳转路由")

    status, payload, _ = call("POST", f"/api/catalog/dev/events/{EVENT9}/simulate",
                              {"action": "PUBLISH"}, token=token1)
    check(status == 200, "模拟活动发布写入 Outbox")
    publish_notif = wait_until(lambda: has_notification(
        lambda n: n["notificationType"] == "ORGANIZER_NEW_EVENT"
        and "微光当代艺术空间 发布了新活动" == n["title"]
        and "当代青年艺术群展" in n["content"]), timeout=25)
    check(publish_notif is not None, "主办方订阅者收到新活动通知",
          f"notif={publish_notif}")

    now = datetime.now(timezone.utc)
    due_sale_start = (now + timedelta(minutes=15, seconds=10)).strftime("%Y-%m-%dT%H:%M:%SZ")
    due_start = (now + timedelta(days=2)).strftime("%Y-%m-%dT%H:%M:%SZ")
    status, payload, text = call("POST", f"/api/catalog/dev/events/{EVENT2}/simulate",
                                 {"action": "CHANGE", "saleStartTime": due_sale_start,
                                  "startTime": due_start}, token=token1)
    check(status == 200, "模拟活动改期到即将开售", f"status={status} body={text[:200]}")
    time.sleep(12)
    status, payload, text = call("POST", "/api/subscription/dev/reminders/scan", token=token1)
    check(status == 200, "触发到期提醒扫描", f"status={status} body={text[:200]}")
    sale_notif = wait_until(lambda: has_notification(
        lambda n: n["notificationType"] == "ON_SALE"
        and "河岸爵士之夜" in n["title"]
        and n["content"].startswith("活动将于")), timeout=25)
    check(sale_notif is not None, "到期提醒扫描生成开售提醒通知",
          f"notif={sale_notif}")

    status, payload, _ = call("POST", f"/api/catalog/dev/events/{EVENT1}/simulate",
                              {"action": "CANCEL", "cancelReason": "天气原因取消"}, token=token1)
    check(status == 200, "模拟活动取消")
    cancel_notif = wait_until(lambda: has_notification(
        lambda n: n["notificationType"] == "EVENT_CANCEL"
        and "城市热浪音乐节 2026" in n["title"]), timeout=25)
    check(cancel_notif is not None, "活动取消通知送达订阅者", f"notif={cancel_notif}")
    status, payload, _ = call("GET", f"/api/catalog/events/{EVENT1}")
    check(ok(status, payload) and payload["data"]["eventStatus"] == "CANCELLED"
          and payload["data"]["cancelReason"] == "天气原因取消", "活动取消状态与原因落库")

    print("== 6. 网关边界与内部接口 ==")
    status, payload, _ = call("GET", "/api/catalog/events?limit=1", with_idem=False)
    check(status == 200 and payload["code"] == "OK", "公开接口匿名可访问")
    status, payload, _ = call("GET", f"/internal/catalog/events/{EVENT1}/snapshot",
                              base="http://127.0.0.1:8082", with_idem=False)
    check(status == 401, "直连服务内部接口无 token 返回 401", f"status={status}")
    status, payload, _ = call("GET", "/internal/catalog/events/1920000000000000001/snapshot", with_idem=False)
    check(status in (401, 404), "网关不暴露内部接口", f"status={status}")

    print(f"\nSUMMARY passed={passed} failed={len(failed)}")
    if failed:
        for item in failed:
            print(" - " + item)
        sys.exit(1)


if __name__ == "__main__":
    main()
