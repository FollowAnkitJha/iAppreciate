from datetime import date, datetime

from pydantic import BaseModel, Field

from app.schemas.auth import UserResponse


class TokenSendRequest(BaseModel):
    receiver_user_id: int = Field(gt=0)
    message: str = Field(min_length=1, max_length=280)


class TokenResponse(BaseModel):
    id: int
    sender: UserResponse
    receiver: UserResponse
    message: str
    token_date: date
    created_at: datetime

    model_config = {"from_attributes": True}


class TokenSendResponse(BaseModel):
    token: TokenResponse
    notification: dict[str, object]


class TokenHistoryResponse(BaseModel):
    sent: list[TokenResponse]
    received: list[TokenResponse]

