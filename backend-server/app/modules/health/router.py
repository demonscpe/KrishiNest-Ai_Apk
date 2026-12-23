from fastapi import APIRouter
from pydantic import BaseModel

from app.core.config import get_settings

router = APIRouter(prefix="/health", tags=["health"])
app_meta_router = APIRouter(prefix="/app", tags=["app metadata"])


class Readiness(BaseModel):
    status: str
    integrations: dict[str, str]


class AppVersionInfo(BaseModel):
    min_supported_version_code: int = 1
    min_supported_version: str = "1.0.0"
    latest_version_code: int = 2
    latest_version: str = "1.1.0"
    force_update: bool = False
    message: str = "KrishiNest AI mobile services operational."
    feature_flags: dict[str, bool] = {
        "payments_enabled": True,
        "polyhouse_3d_enabled": True,
        "assistant_enabled": True,
        "whatsapp_share_enabled": True,
    }


@router.get("/live")
def liveness() -> dict[str, str]:
    return {"status": "alive"}


@router.get("/ready", response_model=Readiness)
def readiness() -> Readiness:
    settings = get_settings()
    return Readiness(
        status="ready",
        integrations={
            "firebase": "configured" if settings.firebase_configured else "not_configured",
            "supabase_storage": (
                "configured" if settings.supabase_configured else "not_configured"
            ),
        },
    )


@app_meta_router.get("/version", response_model=AppVersionInfo)
def get_app_version() -> AppVersionInfo:
    return AppVersionInfo()
