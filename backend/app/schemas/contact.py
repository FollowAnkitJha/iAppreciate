from pydantic import BaseModel, Field

from app.schemas.auth import UserResponse


class ContactSyncItem(BaseModel):
    display_name: str = Field(min_length=1, max_length=120)
    phone: str = Field(min_length=4, max_length=40)


class ContactsSyncRequest(BaseModel):
    contacts: list[ContactSyncItem] = Field(default_factory=list, max_length=2000)


class ContactResponse(BaseModel):
    id: int
    display_name: str
    phone: str
    normalized_phone: str
    matched_user: UserResponse | None = None
    can_send_token: bool
    invite_required: bool

    model_config = {"from_attributes": True}

