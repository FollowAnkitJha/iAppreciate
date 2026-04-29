from fastapi import APIRouter, Depends, HTTPException, status
from google.auth.transport import requests as google_requests
from google.oauth2 import id_token
from sqlalchemy import or_, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.core.config import get_settings
from app.core.security import hash_password, verify_password
from app.db.database import get_db
from app.models.user import User
from app.schemas.auth import AuthResponse, GoogleLoginRequest, LoginRequest, UserCreate
from app.services.phone import normalize_phone

router = APIRouter(prefix="/auth", tags=["auth"])


@router.post("/register", response_model=AuthResponse, status_code=status.HTTP_201_CREATED)
def register(payload: UserCreate, db: Session = Depends(get_db)) -> AuthResponse:
    phone = normalize_phone(payload.phone)
    email = payload.email.lower()
    username = payload.username.strip()

    existing = db.scalar(
        select(User).where(or_(User.email == email, User.phone == phone, User.username == username))
    )
    if existing:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="User already exists")

    user = User(
        username=username,
        email=email,
        phone=phone,
        password_hash=hash_password(payload.password),
    )
    db.add(user)
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="User already exists") from exc
    db.refresh(user)
    return AuthResponse(user=user, dev_user_id=user.id)


@router.post("/login", response_model=AuthResponse)
def login(payload: LoginRequest, db: Session = Depends(get_db)) -> AuthResponse:
    identifier = payload.identifier.strip().lower()
    phone_identifier = None
    try:
        phone_identifier = normalize_phone(payload.identifier)
    except ValueError:
        pass

    user = db.scalar(
        select(User).where(
            or_(
                User.email == identifier,
                User.username == payload.identifier.strip(),
                User.phone == phone_identifier,
            )
        )
    )
    if not user or not verify_password(payload.password, user.password_hash):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid credentials")
    return AuthResponse(user=user, dev_user_id=user.id)


@router.post("/google", response_model=AuthResponse)
def google_login(payload: GoogleLoginRequest, db: Session = Depends(get_db)) -> AuthResponse:
    settings = get_settings()
    if not settings.google_client_id:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="GOOGLE_CLIENT_ID is not configured",
        )

    try:
        claims = id_token.verify_oauth2_token(
            payload.id_token,
            google_requests.Request(),
            settings.google_client_id,
        )
    except ValueError as exc:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid Google token") from exc

    subject = claims["sub"]
    email = claims.get("email", "").lower()
    if not email:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Google token has no email")

    user = db.scalar(select(User).where(or_(User.google_subject == subject, User.email == email)))
    if user:
        user.google_subject = subject
    else:
        if not payload.phone:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Phone number is required for first Google login",
            )
        base_username = payload.username or email.split("@", 1)[0]
        user = User(
            username=base_username[:50],
            email=email,
            phone=normalize_phone(payload.phone),
            google_subject=subject,
            password_hash=None,
        )
        db.add(user)

    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Google user conflicts with existing data") from exc
    db.refresh(user)
    return AuthResponse(user=user, dev_user_id=user.id)

