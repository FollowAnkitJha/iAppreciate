from sqlalchemy import select
from sqlalchemy.orm import Session

from app.models.device_token import DeviceToken
from app.models.token import AppreciationToken
from app.models.user import User


class NotificationService:
    def __init__(self, server_key: str | None) -> None:
        self.server_key = server_key

    def send_token_received(
        self,
        db: Session,
        *,
        token: AppreciationToken,
        sender: User,
        receiver: User,
    ) -> dict[str, object]:
        device_tokens = db.scalars(
            select(DeviceToken).where(DeviceToken.user_id == receiver.id)
        ).all()

        if not device_tokens:
            return {"status": "skipped", "reason": "receiver_has_no_registered_devices"}

        if not self.server_key:
            return {
                "status": "dev_ready",
                "reason": "fcm_server_key_not_configured",
                "device_count": len(device_tokens),
                "title": "You received an appreciation",
                "body": f"{sender.username} sent you today's token",
                "token_id": token.id,
            }

        # The actual FCM HTTP call belongs here once Firebase credentials are available.
        return {"status": "queued", "device_count": len(device_tokens), "token_id": token.id}

