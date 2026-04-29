from pydantic import BaseModel, EmailStr, Field


class UserCreate(BaseModel):
    username: str = Field(min_length=3, max_length=50)
    email: EmailStr
    password: str = Field(min_length=8, max_length=128)
    phone: str = Field(min_length=6, max_length=40)


class LoginRequest(BaseModel):
    identifier: str = Field(min_length=3, max_length=255)
    password: str = Field(min_length=1, max_length=128)


class GoogleLoginRequest(BaseModel):
    id_token: str = Field(min_length=10)
    phone: str | None = Field(default=None, max_length=40)
    username: str | None = Field(default=None, max_length=50)


class UserResponse(BaseModel):
    id: int
    username: str
    email: EmailStr
    phone: str

    model_config = {"from_attributes": True}


class AuthResponse(BaseModel):
    user: UserResponse
    dev_user_id: int
    auth_mode: str = "dev-header"

