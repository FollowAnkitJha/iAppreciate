from datetime import datetime

from pydantic import BaseModel

from app.schemas.auth import UserResponse


class BlockResponse(BaseModel):
    id: int
    blocked: UserResponse
    created_at: datetime

    model_config = {"from_attributes": True}

