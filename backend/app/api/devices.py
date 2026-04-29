from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.database import get_db
from app.models.device_token import DeviceToken
from app.models.user import User
from app.schemas.device import DeviceRegisterRequest, DeviceRegisterResponse

router = APIRouter(prefix="/devices", tags=["devices"])


@router.post("/register", response_model=DeviceRegisterResponse)
def register_device(
    payload: DeviceRegisterRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> DeviceRegisterResponse:
    device = db.scalar(select(DeviceToken).where(DeviceToken.fcm_token == payload.fcm_token))
    if not device:
        device = DeviceToken(fcm_token=payload.fcm_token)
        db.add(device)
    device.user_id = current_user.id
    device.platform = payload.platform
    db.commit()
    db.refresh(device)
    return DeviceRegisterResponse.model_validate(device)

