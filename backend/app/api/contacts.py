from fastapi import APIRouter, Depends
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.db.database import get_db
from app.models.contact import Contact
from app.models.user import User
from app.schemas.contact import ContactResponse, ContactsSyncRequest
from app.services.phone import normalize_phone

router = APIRouter(prefix="/contacts", tags=["contacts"])


def _to_response(contact: Contact) -> ContactResponse:
    matched_user = contact.matched_user
    return ContactResponse(
        id=contact.id,
        display_name=contact.display_name,
        phone=contact.phone,
        normalized_phone=contact.normalized_phone,
        matched_user=matched_user,
        can_send_token=matched_user is not None,
        invite_required=matched_user is None,
    )


@router.post("/sync", response_model=list[ContactResponse])
def sync_contacts(
    payload: ContactsSyncRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> list[ContactResponse]:
    seen: set[str] = set()

    for item in payload.contacts:
        normalized_phone = normalize_phone(item.phone)
        if normalized_phone in seen or normalized_phone == current_user.phone:
            continue
        seen.add(normalized_phone)

        matched_user = db.scalar(
            select(User).where(User.phone == normalized_phone, User.id != current_user.id)
        )
        contact = db.scalar(
            select(Contact).where(
                Contact.owner_user_id == current_user.id,
                Contact.normalized_phone == normalized_phone,
            )
        )

        if not contact:
            contact = Contact(
                owner_user_id=current_user.id,
                display_name=item.display_name.strip(),
                phone=item.phone,
                normalized_phone=normalized_phone,
            )
            db.add(contact)

        contact.display_name = item.display_name.strip()
        contact.phone = item.phone
        contact.matched_user_id = matched_user.id if matched_user else None
        contact.matched_user = matched_user

    db.commit()
    return [_to_response(contact) for contact in _list_contacts(db, current_user.id)]


@router.get("", response_model=list[ContactResponse])
def list_contacts(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> list[ContactResponse]:
    return [_to_response(contact) for contact in _list_contacts(db, current_user.id)]


def _list_contacts(db: Session, owner_user_id: int) -> list[Contact]:
    return db.scalars(
        select(Contact)
        .where(Contact.owner_user_id == owner_user_id)
        .order_by(Contact.display_name.asc())
    ).all()
