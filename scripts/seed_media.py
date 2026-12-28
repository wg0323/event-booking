#!/usr/bin/env python3
"""上传设计素材图片到本地 MinIO 桶（seed 媒体对象真实可用）。

仅用于本地开发：读取 deploy/.env，使用 S3 SigV4 上传 design/assets/android/images 下的
event-*.jpg 与 avatar-*.jpg 到 event-booking 桶的 event/、avatar/ 前缀。
"""
import datetime
import hashlib
import hmac
import sys
import urllib.parse
from pathlib import Path

import requests

ROOT = Path(__file__).resolve().parent.parent
BUCKET = "event-booking"
REGION = "us-east-1"


def load_env():
    values = {}
    env_file = ROOT / "deploy" / ".env"
    if env_file.exists():
        for line in env_file.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values


ENV = load_env()
ENDPOINT = ENV.get("MINIO_MEDIA_ENDPOINT", "http://127.0.0.1:9000").rstrip("/")
ACCESS_KEY = ENV.get("MINIO_ROOT_USER", "")
SECRET_KEY = ENV.get("MINIO_ROOT_PASSWORD", "")
HOST = urllib.parse.urlparse(ENDPOINT).netloc


def _sign(key, msg):
    return hmac.new(key, msg.encode("utf-8"), hashlib.sha256).digest()


def signed_headers(method, path, body=b"", extra_headers=None):
    now = datetime.datetime.utcnow()
    amz_date = now.strftime("%Y%m%dT%H%M%SZ")
    date_stamp = now.strftime("%Y%m%d")
    payload_hash = hashlib.sha256(body).hexdigest()
    canonical_uri = urllib.parse.quote(path, safe="/~")
    headers = {
        "host": HOST,
        "x-amz-content-sha256": payload_hash,
        "x-amz-date": amz_date,
    }
    if extra_headers:
        headers.update({k.lower(): v for k, v in extra_headers.items()})
    sorted_keys = sorted(headers.keys())
    signed = ";".join(sorted_keys)
    canonical_headers = "".join(f"{k}:{headers[k]}\n" for k in sorted_keys)
    canonical_request = "\n".join(
        [method, canonical_uri, "", canonical_headers, signed, payload_hash]
    )
    scope = f"{date_stamp}/{REGION}/s3/aws4_request"
    string_to_sign = "\n".join(
        [
            "AWS4-HMAC-SHA256",
            amz_date,
            scope,
            hashlib.sha256(canonical_request.encode("utf-8")).hexdigest(),
        ]
    )
    k_date = _sign(("AWS4" + SECRET_KEY).encode("utf-8"), date_stamp)
    k_region = _sign(k_date, REGION)
    k_service = _sign(k_region, "s3")
    k_signing = _sign(k_service, "aws4_request")
    signature = hmac.new(
        k_signing, string_to_sign.encode("utf-8"), hashlib.sha256
    ).hexdigest()
    authorization = (
        f"AWS4-HMAC-SHA256 Credential={ACCESS_KEY}/{scope}, "
        f"SignedHeaders={signed}, Signature={signature}"
    )
    result = {k: v for k, v in headers.items() if k != "host"}
    result["Authorization"] = authorization
    return result


def ensure_bucket():
    path = f"/{BUCKET}"
    headers = signed_headers("PUT", path)
    resp = requests.put(ENDPOINT + path, headers=headers, timeout=30)
    if resp.status_code not in (200, 409):
        raise RuntimeError(f"create bucket failed status={resp.status_code} body={resp.text[:300]}")


def upload(local_path, object_key, content_type):
    path = f"/{BUCKET}/{object_key}"
    data = local_path.read_bytes()
    headers = signed_headers("PUT", path, data, {"content-type": content_type})
    headers["Content-Type"] = content_type
    resp = requests.put(ENDPOINT + path, data=data, headers=headers, timeout=60)
    if resp.status_code not in (200, 201):
        raise RuntimeError(f"upload {object_key} failed status={resp.status_code} body={resp.text[:300]}")
    print(f"uploaded {object_key} ({len(data)} bytes)")


def main():
    if not ACCESS_KEY or not SECRET_KEY:
        print("MINIO_ROOT_USER / MINIO_ROOT_PASSWORD 未配置，跳过媒体上传", file=sys.stderr)
        return 1
    images_dir = ROOT / "design" / "assets" / "android" / "images"
    if not images_dir.exists():
        print(f"设计素材目录不存在: {images_dir}", file=sys.stderr)
        return 1
    ensure_bucket()
    count = 0
    for file in sorted(images_dir.glob("*.jpg")):
        name = file.name
        if name.startswith("event-"):
            upload(file, f"event/{name}", "image/jpeg")
            count += 1
        elif name.startswith("avatar-"):
            upload(file, f"avatar/{name}", "image/jpeg")
            count += 1
    print(f"media upload done, {count} objects")
    return 0


if __name__ == "__main__":
    sys.exit(main())
