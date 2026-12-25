from hashlib import sha256

from app.core import cache as cache_module


class FakeRedis:
    def __init__(self, fail=False):
        self.store = {}
        self.fail = fail
        self.ttls = {}

    def get(self, key):
        if self.fail:
            raise RuntimeError("redis down")
        return self.store.get(key)

    def setex(self, key, ttl, value):
        if self.fail:
            raise RuntimeError("redis down")
        self.store[key] = value
        self.ttls[key] = ttl

    def delete(self, *keys):
        if self.fail:
            raise RuntimeError("redis down")
        for key in keys:
            self.store.pop(key, None)

    def scan_iter(self, match="*", count=100):
        if self.fail:
            raise RuntimeError("redis down")
        prefix = match.rstrip("*")
        return [k for k in list(self.store) if k.startswith(prefix)]

    def ping(self):
        if self.fail:
            raise RuntimeError("redis down")
        return True


def test_cache_disabled_without_redis_url(monkeypatch):
    monkeypatch.setattr(cache_module, "_get_redis_client", lambda: None)
    assert cache_module.cache_set_json("kn:mp:nurseries", [{"id": "1"}]) is False
    assert cache_module.cache_get_json("kn:mp:nurseries") is None
    assert cache_module.cache_status() == {"backend": "disabled", "connected": False}


def test_cache_set_get_and_invalidation(monkeypatch):
    fake = FakeRedis()
    monkeypatch.setattr(cache_module, "_get_redis_client", lambda: fake)

    owner_uid = "owner-123"
    public_id = sha256(owner_uid.encode("utf-8")).hexdigest()
    listing_key = cache_module.make_query_cache_key(cache_module.PREFIX_LISTINGS, {"sort": "crop"})
    nursery_key = f"{cache_module.PREFIX_NURSERY}{public_id}"
    reviews_key = f"{cache_module.PREFIX_REVIEWS}{public_id}"

    assert cache_module.cache_set_json(cache_module.KEY_NURSERIES, [{"id": public_id}], ttl_seconds=60) is True
    assert cache_module.cache_set_json(listing_key, {"items": [{"id": "L1"}], "headers": {}}, ttl_seconds=45) is True
    assert cache_module.cache_set_json(nursery_key, {"id": public_id}, ttl_seconds=60) is True
    assert cache_module.cache_set_json(reviews_key, {"reviews": []}, ttl_seconds=60) is True

    assert cache_module.cache_get_json(listing_key)["items"][0]["id"] == "L1"
    assert fake.ttls[listing_key] == 45

    cache_module.invalidate_marketplace_listing_caches(owner_uid)
    assert cache_module.cache_get_json(cache_module.KEY_NURSERIES) is None
    assert cache_module.cache_get_json(nursery_key) is None
    assert cache_module.cache_get_json(listing_key) is None
    assert cache_module.cache_get_json(reviews_key) == {"reviews": []}

    cache_module.cache_set_json(cache_module.KEY_NURSERIES, [{"id": public_id}], ttl_seconds=60)
    cache_module.cache_set_json(nursery_key, {"id": public_id}, ttl_seconds=60)
    cache_module.invalidate_marketplace_review_caches(public_id, include_listings=False)
    assert cache_module.cache_get_json(reviews_key) is None
    assert cache_module.cache_get_json(nursery_key) is None
    assert cache_module.cache_get_json(cache_module.KEY_NURSERIES) is None
    assert cache_module.cache_status() == {"backend": "redis", "connected": True}


def test_cache_fails_open_when_redis_errors(monkeypatch):
    fake = FakeRedis(fail=True)
    monkeypatch.setattr(cache_module, "_get_redis_client", lambda: fake)

    assert cache_module.cache_get_json("kn:mp:nurseries") is None
    assert cache_module.cache_set_json("kn:mp:nurseries", []) is False
    cache_module.invalidate_marketplace_listing_caches("owner-1")
    cache_module.invalidate_marketplace_review_caches("a" * 64)
    assert cache_module.cache_status() == {"backend": "redis", "connected": False}
