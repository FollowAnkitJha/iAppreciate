# iAppreciate

iAppreciate is a native Android app plus FastAPI backend for sending one meaningful appreciation token per day.

## Structure

- `backend/` - FastAPI, SQLAlchemy, Alembic, PostgreSQL, pytest.
- `android/` - Kotlin, Jetpack Compose, Material 3 Android app.

## Run backend

Create the local PostgreSQL database `iappreciate` through pgAdmin, then update `backend/.env` from `backend/.env.example`.

```bash
cd backend
python3 -m venv .venv
. .venv/bin/activate
pip install -e ".[dev]"
alembic upgrade head
uvicorn app.main:app --reload
```

## Run Android

Open `android/` in Android Studio and run the app on the Pixel API 34 emulator. The app uses `http://10.0.2.2:8000` to reach the backend from the emulator.

Google sign-in and FCM are wired as configuration-ready development paths. Add valid Google/Firebase values before expecting live external sign-in or push delivery.

