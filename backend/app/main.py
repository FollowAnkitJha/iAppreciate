from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api import auth, blocks, contacts, devices, tokens


app = FastAPI(title="iAppreciate API", version="0.1.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


app.include_router(auth.router)
app.include_router(contacts.router)
app.include_router(tokens.router)
app.include_router(blocks.router)
app.include_router(devices.router)

