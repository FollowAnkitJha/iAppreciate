from pydantic import BaseModel, Field


class DeviceRegisterRequest(BaseModel):
    fcm_token: str = Field(min_length=8, max_length=512)
    platform: str = Field(default="android", max_length=30)


class DeviceRegisterResponse(BaseModel):
    id: int
    platform: str
    fcm_token: str

    model_config = {"from_attributes": True}

