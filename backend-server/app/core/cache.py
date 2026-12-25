"""Optional Redis response cache for high-read public marketplace endpoints.

- Automatically enabled when REDIS_URL is configured (supports redis:// and rediss:// TLS URLs).
- Fails open on any Redis error so requests never break if Redis is temporarily unavailable.
- Provides clean prefix/key invalidation helpers called on listing, review, and stock-deducting writes.
"""

from __future__ import annotations

from hashlib import sha256
import json
import logging
from threading import Lock
from typing import Any

from app.core.config import get_settings

logger = logging.getLogger("krishinest.cache")

_client: Any = None
_client_url: str | None = None
_client_lock = Lock()

# Cache key prefixes for easy targeted invalidation
KEY_NURSERIES = "kn:mp:nurseries"
PREFIX_LISTINGS = "kn:mp:listings:"
PREFIX_NURSERY = "kn:mp:nursery:"
PREFIX_REVIEWS = "kn:mp:reviews:"


def _get_redis_client() -> Any:
    """Return a cached Redis client when REDIS_URL is configured, else None."""
    global _client, _client_url
    url = (get_settings().redis_url or "").strip()
    if not url:
        return None
    with _client_lock:
        if _client is not None and _client_url == url:
            return _client
        try:
            import redis

            _client = redis.Redis.from_url(
                url,
                decode_responses=True,
                socket_connect_timeout=2.0,
                socket_timeout=2.0,
                health_check_interval=30,
            )
            _client_url = url
            return _client
        except Exception as exc:
            logger.warning("Redis cache client unavailable, running uncached: %s", exc)
            _client = None
            _client_url = None
            return None


def reset_cache_client() -> None:
    """Clear the cached client reference (used by tests and config reloads)."""
    global _client, _client_url
    with _client_lock:
        _client = None
        _client_url = None


def make_query_cache_key(prefix: str, params: dict[str, Any]) -> str:
    canonical = json.dumps(params, sort_keys=True, default=str, separators=(",", ":"))
    digest = sha256(canonical.encode("utf-8")).hexdigest()[:24]
    return f"{prefix}{digest}"


def cache_get_json(key: str) -> Any | None:
    client = _get_redis_client()
    if client is None:
        return None
    try:
        raw = client.get(key)
        if not raw:
            return None
        return json.loads(raw)
    except Exception as exc:
        logger.warning("Redis cache GET failed for %s: %s", key, exc)
        return None


def cache_set_json(key: str, value: Any, ttl_seconds: int = 60) -> bool:
    client = _get_redis_client()
    if client is None:
        return False
    try:
        payload = json.dumps(value, default=str, separators=(",", ":"))
        client.setex(key, max(1, int(ttl_seconds)), payload)
        return True
    except Exception as exc:
        logger.warning("Redis cache SET failed for %s: %s", key, exc)
        return False


def cache_delete_keys(*keys: str) -> None:
    valid = [k for k in keys if k]
    if not valid:
        return
    client = _get_redis_client()
    if client is None:
        return
    try:
        client.delete(*valid)
    except Exception as exc:
        logger.warning("Redis cache DELETE failed: %s", exc)


def cache_delete_prefix(prefix: str) -> None:
    if not prefix:
        return
    client = _get_redis_client()
    if client is None:
        return
    try:
        batch: list[str] = []
        for key in client.scan_iter(match=f"{prefix}*", count=100):
            batch.append(key)
            if len(batch) >= 100:
                client.delete(*batch)
                batch.clear()
        if batch:
            client.delete(*batch)
    except Exception as exc:
        logger.warning("Redis cache prefix invalidation failed for %s: %s", prefix, exc)


def invalidate_marketplace_listing_caches(owner_uid: str | None = None) -> None:
    keys = [KEY_NURSERIES]
    if owner_uid:
        keys.append(f"{PREFIX_NURSERY}{sha256(owner_uid.encode('utf-8')).hexdigest()}")
    cache_delete_keys(*keys)
    cache_delete_prefix(PREFIX_LISTINGS)


def invalidate_marketplace_review_caches(public_id: str, include_listings: bool = True) -> None:
    keys = [f"{PREFIX_REVIEWS}{public_id}", f"{PREFIX_NURSERY}{public_id}", KEY_NURSERIES]
    cache_delete_keys(*keys)
    if include_listings:
        cache_delete_prefix(PREFIX_LISTINGS)


def cache_status() -> dict[str, Any]:
    client = _get_redis_client()
    if client is None:
        return {"backend": "disabled", "connected": False}
    try:
        ok = bool(client.ping())
        return {"backend": "redis", "connected": ok}
    except Exception:
        return {"backend": "redis", "connected": False}
