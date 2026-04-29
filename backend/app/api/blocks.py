from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, joinedload

from app.api.deps import get_current_user
from app.db.database import get_db
from app.models.block import Block
from app.models.user import User
from app.schemas.block import BlockResponse

router = APIRouter(prefix="/blocks", tags=["blocks"])


@router.post("/{user_id}", response_model=BlockResponse, status_code=status.HTTP_201_CREATED)
def block_user(
    user_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> BlockResponse:
    if user_id == current_user.id:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="You cannot block yourself")
    blocked = db.get(User, user_id)
    if not blocked:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="User not found")

    block = Block(blocker_id=current_user.id, blocked_id=user_id)
    db.add(block)
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        block = db.scalar(
            select(Block)
            .options(joinedload(Block.blocked))
            .where(Block.blocker_id == current_user.id, Block.blocked_id == user_id)
        )
        return BlockResponse.model_validate(block)

    block = db.scalar(select(Block).options(joinedload(Block.blocked)).where(Block.id == block.id))
    return BlockResponse.model_validate(block)


@router.delete("/{user_id}", status_code=status.HTTP_204_NO_CONTENT)
def unblock_user(
    user_id: int,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> None:
    block = db.scalar(
        select(Block).where(Block.blocker_id == current_user.id, Block.blocked_id == user_id)
    )
    if block:
        db.delete(block)
        db.commit()


@router.get("", response_model=list[BlockResponse])
def list_blocks(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> list[BlockResponse]:
    blocks = db.scalars(
        select(Block)
        .options(joinedload(Block.blocked))
        .where(Block.blocker_id == current_user.id)
        .order_by(Block.created_at.desc())
    ).all()
    return [BlockResponse.model_validate(block) for block in blocks]

