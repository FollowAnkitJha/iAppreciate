from datetime import datetime

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import desc, or_, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, joinedload

from app.api.deps import get_current_user
from app.core.config import get_settings
from app.db.database import get_db
from app.models.block import Block
from app.models.token import AppreciationToken
from app.models.user import User
from app.schemas.token import TokenHistoryResponse, TokenResponse, TokenSendRequest, TokenSendResponse
from app.services.notifications import NotificationService

router = APIRouter(prefix="/tokens", tags=["tokens"])


@router.post("/send", response_model=TokenSendResponse, status_code=status.HTTP_201_CREATED)
def send_token(
    payload: TokenSendRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> TokenSendResponse:
    if payload.receiver_user_id == current_user.id:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="You cannot send a token to yourself")

    receiver = db.get(User, payload.receiver_user_id)
    if not receiver:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Receiver not found")

    block_exists = db.scalar(
        select(Block).where(
            or_(
                (Block.blocker_id == current_user.id) & (Block.blocked_id == receiver.id),
                (Block.blocker_id == receiver.id) & (Block.blocked_id == current_user.id),
            )
        )
    )
    if block_exists:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Token cannot be sent because of a block")

    today = datetime.now(get_settings().timezone).date()
    token = AppreciationToken(
        sender_id=current_user.id,
        receiver_id=receiver.id,
        message=payload.message.strip(),
        token_date=today,
    )
    db.add(token)
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="You have already sent today's appreciation token",
        ) from exc

    token = db.scalar(
        select(AppreciationToken)
        .options(joinedload(AppreciationToken.sender), joinedload(AppreciationToken.receiver))
        .where(AppreciationToken.id == token.id)
    )
    notification = NotificationService(get_settings().fcm_server_key).send_token_received(
        db,
        token=token,
        sender=current_user,
        receiver=receiver,
    )
    return TokenSendResponse(token=TokenResponse.model_validate(token), notification=notification)


@router.get("/history", response_model=TokenHistoryResponse)
def token_history(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> TokenHistoryResponse:
    options = [joinedload(AppreciationToken.sender), joinedload(AppreciationToken.receiver)]
    sent = db.scalars(
        select(AppreciationToken)
        .options(*options)
        .where(AppreciationToken.sender_id == current_user.id)
        .order_by(desc(AppreciationToken.created_at))
    ).all()
    received = db.scalars(
        select(AppreciationToken)
        .options(*options)
        .where(AppreciationToken.receiver_id == current_user.id)
        .order_by(desc(AppreciationToken.created_at))
    ).all()
    return TokenHistoryResponse(
        sent=[TokenResponse.model_validate(token) for token in sent],
        received=[TokenResponse.model_validate(token) for token in received],
    )

