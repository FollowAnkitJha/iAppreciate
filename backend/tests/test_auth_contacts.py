from fastapi.testclient import TestClient

from tests.conftest import register_user


def test_register_and_login(client: TestClient) -> None:
    created = register_user(client, "ankit", "ankit@example.com", "9876543210")

    response = client.post(
        "/auth/login",
        json={"identifier": "ankit@example.com", "password": "password123"},
    )

    assert response.status_code == 200
    body = response.json()
    assert body["dev_user_id"] == created["dev_user_id"]
    assert body["user"]["phone"] == "+919876543210"


def test_contact_sync_matches_registered_users_and_marks_invites(client: TestClient) -> None:
    sender = register_user(client, "sender", "sender@example.com", "9000000001")
    receiver = register_user(client, "receiver", "receiver@example.com", "9000000002")

    response = client.post(
        "/contacts/sync",
        headers={"X-Dev-User-Id": str(sender["dev_user_id"])},
        json={
            "contacts": [
                {"display_name": "Receiver", "phone": "9000000002"},
                {"display_name": "Not Registered", "phone": "9000000003"},
            ]
        },
    )

    assert response.status_code == 200, response.text
    contacts = response.json()
    matched = next(item for item in contacts if item["display_name"] == "Receiver")
    invite = next(item for item in contacts if item["display_name"] == "Not Registered")
    assert matched["matched_user"]["id"] == receiver["dev_user_id"]
    assert matched["can_send_token"] is True
    assert invite["matched_user"] is None
    assert invite["invite_required"] is True


def test_google_login_requires_configuration(client: TestClient) -> None:
    response = client.post("/auth/google", json={"id_token": "fake-token-value"})

    assert response.status_code == 503
    assert response.json()["detail"] == "GOOGLE_CLIENT_ID is not configured"

