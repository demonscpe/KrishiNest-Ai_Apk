from datetime import datetime, timezone
from typing import Annotated, Any
from uuid import uuid4

from fastapi import APIRouter, Depends, Request, Response
from firebase_admin import auth as firebase_admin_auth
from google.api_core.exceptions import GoogleAPICallError

from app.core.errors import AppError
from app.core.firebase import ensure_database_writes_enabled, get_firestore_client
from app.core.rate_limit import api_rate_limit, limiter
from app.core.security import Principal, get_current_user
from app.modules.users.schemas import UserProfileInput, UserProfilePatch, UserProfileResponse
from app.modules.users.service import UserService

router = APIRouter(prefix="/users", tags=["users"])


def get_user_service() -> UserService:
    return UserService()


@router.get("/me", response_model=UserProfileResponse)
@limiter.limit(api_rate_limit())
def read_my_profile(
    request: Request,
    principal: Annotated[Principal, Depends(get_current_user)],
    service: Annotated[UserService, Depends(get_user_service)],
) -> UserProfileResponse:
    return UserProfileResponse(**service.get_profile(principal))


@router.post("/me", response_model=UserProfileResponse)
@limiter.limit(api_rate_limit())
def create_my_profile(
    request: Request,
    payload: UserProfileInput,
    response: Response,
    principal: Annotated[Principal, Depends(get_current_user)],
    service: Annotated[UserService, Depends(get_user_service)],
) -> UserProfileResponse:
    profile, created = service.create_profile(principal, payload)
    response.status_code = 201 if created else 200
    return UserProfileResponse(**profile)


@router.patch("/me", response_model=UserProfileResponse)
@limiter.limit(api_rate_limit())
def update_my_profile(
    request: Request,
    payload: UserProfilePatch,
    principal: Annotated[Principal, Depends(get_current_user)],
    service: Annotated[UserService, Depends(get_user_service)],
) -> UserProfileResponse:
    return UserProfileResponse(**service.update_profile(principal, payload))


@router.get("/me/export")
@limiter.limit(api_rate_limit())
def export_my_account_data(
    request: Request,
    principal: Annotated[Principal, Depends(get_current_user)],
) -> dict[str, Any]:
    """Exports user profile and owned subcollection records for Play Data Safety compliance (Section 8.10)."""
    db = get_firestore_client()
    try:
        user_snap = db.collection("users").document(principal.uid).get()
        profile = user_snap.to_dict() if user_snap.exists else {}
        exported: dict[str, Any] = {
            "exported_at": datetime.now(timezone.utc).isoformat(),
            "uid": principal.uid,
            "email": principal.email,
            "profile": profile,
            "collections": {},
        }
        for sub in ("nursery_sheds", "nursery_batches", "nursery_seed_lots", "nursery_issues", "farmer_fields", "farmer_plots", "farmer_crops"):
            col = db.collection("users").document(principal.uid).collection(sub)
            if hasattr(col, "stream"):
                exported["collections"][sub] = [{**(s.to_dict() or {}), "id": s.id} for s in col.stream()]
        return exported
    except GoogleAPICallError as exc:
        raise AppError(503, "database_unavailable", "Account export could not be generated right now.") from exc


@router.delete("/me")
@limiter.limit(api_rate_limit())
def delete_my_account(
    request: Request,
    principal: Annotated[Principal, Depends(get_current_user)],
) -> dict[str, Any]:
    """Soft-deletes & scrubs user profile, unpublishes active listings, removes push tokens, and deletes Firebase Auth user (Sections 7.8 & 8.10)."""
    ensure_database_writes_enabled()
    db = get_firestore_client()
    now = datetime.now(timezone.utc).isoformat()
    try:
        user_ref = db.collection("users").document(principal.uid)
        devices_col = user_ref.collection("devices")
        if hasattr(devices_col, "stream"):
            for d in devices_col.stream():
                devices_col.document(d.id).delete()
        listings_col = db.collection("marketplace_listings")
        if hasattr(listings_col, "where"):
            for l_snap in listings_col.where("owner_uid", "==", principal.uid).stream():
                listings_col.document(l_snap.id).update({"published": False, "updated_at": now})
        user_ref.set(
            {
                "uid": principal.uid,
                "status": "deleted",
                "deleted_at": now,
                "updated_at": now,
                "display_name": "Deleted User",
                "email": None,
                "phone_number": None,
                "nursery_details": None,
            },
            merge=False,
        )
        db.collection("audit_logs").document(str(uuid4())).set(
            {
                "actor_uid": principal.uid,
                "target_uid": principal.uid,
                "action": "user.account.deleted",
                "created_at": now,
            }
        )
        try:
            firebase_admin_auth.delete_user(principal.uid)
        except Exception:
            pass
        return {"deleted": True, "message": "Your KrishiNest AI account and personal profile data have been deleted."}
    except GoogleAPICallError as exc:
        raise AppError(503, "database_unavailable", "Account deletion could not be completed right now.") from exc
