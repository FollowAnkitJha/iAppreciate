# iAppreciate Backend

FastAPI backend for the iAppreciate Android app.

## Local setup

1. Create a PostgreSQL database named `iappreciate`. In pgAdmin, open the Query Tool on your local server and run `sql/create_database.sql`.
2. Copy `.env.example` to `.env` and update `DATABASE_URL` with your local pgAdmin/PostgreSQL credentials.
3. Install dependencies in a virtual environment:

```bash
python3 -m venv .venv
. .venv/bin/activate
pip install -e ".[dev]"
```

4. Run migrations and start the API:

```bash
alembic upgrade head
uvicorn app.main:app --reload
```

The Android emulator should call this API at `http://10.0.2.2:8000`.

## Development auth

APIs are intentionally not bearer-token protected yet. User-specific routes use
`X-Dev-User-Id` until bearer authentication is added.
