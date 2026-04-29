from fastapi import Depends, Header, HTTPException, status
from sqlalchemy.orm import Session

from app.db.database import get_db
from app.models.user import User


def get_current_user(
    x_dev_user_id: int | None = Header(default=None, alias="X-Dev-User-Id"),
    db: Session = Depends(get_db),
) -> User:
    if x_dev_user_id is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="X-Dev-User-Id header is required until bearer auth is enabled",
        )

    user = db.get(User, x_dev_user_id)
    if not user:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Unknown dev user")
    return user

