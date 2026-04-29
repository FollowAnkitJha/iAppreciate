from fastapi.testclient import TestClient

from tests.conftest import register_user


def test_one_daily_token_and_history(client: TestClient) -> None:
    sender = register_user(client, "sender", "sender@example.com", "9000000101")
    receiver = register_user(client, "receiver", "receiver@example.com", "9000000102")

    device_response = client.post(
        "/devices/register",
        headers={"X-Dev-User-Id": str(receiver["dev_user_id"])},
        json={"fcm_token": "dev-fcm-token-12345", "platform": "android"},
    )
    assert device_response.status_code == 200

    send_response = client.post(
        "/tokens/send",
        headers={"X-Dev-User-Id": str(sender["dev_user_id"])},
        json={"receiver_user_id": receiver["dev_user_id"], "message": "You made today better."},
    )
    assert send_response.status_code == 201, send_response.text
    assert send_response.json()["notification"]["status"] == "dev_ready"

    duplicate_response = client.post(
        "/tokens/send",
        headers={"X-Dev-User-Id": str(sender["dev_user_id"])},
        json={"receiver_user_id": receiver["dev_user_id"], "message": "Second token"},
    )
    assert duplicate_response.status_code == 409

    sender_history = client.get(
        "/tokens/history",
        headers={"X-Dev-User-Id": str(sender["dev_user_id"])},
    )
    receiver_history = client.get(
        "/tokens/history",
        headers={"X-Dev-User-Id": str(receiver["dev_user_id"])},
    )

    assert len(sender_history.json()["sent"]) == 1
    assert len(receiver_history.json()["received"]) == 1


def test_block_prevents_token_send_and_unblock_allows(client: TestClient) -> None:
    sender = register_user(client, "sender", "sender@example.com", "9000000201")
    receiver = register_user(client, "receiver", "receiver@example.com", "9000000202")

    block_response = client.post(
        f"/blocks/{sender['dev_user_id']}",
        headers={"X-Dev-User-Id": str(receiver["dev_user_id"])},
    )
    assert block_response.status_code == 201

    blocked_send = client.post(
        "/tokens/send",
        headers={"X-Dev-User-Id": str(sender["dev_user_id"])},
        json={"receiver_user_id": receiver["dev_user_id"], "message": "Blocked"},
    )
    assert blocked_send.status_code == 403

    unblock_response = client.delete(
        f"/blocks/{sender['dev_user_id']}",
        headers={"X-Dev-User-Id": str(receiver["dev_user_id"])},
    )
    assert unblock_response.status_code == 204

    allowed_send = client.post(
        "/tokens/send",
        headers={"X-Dev-User-Id": str(sender["dev_user_id"])},
        json={"receiver_user_id": receiver["dev_user_id"], "message": "Thanks for being kind."},
    )
    assert allowed_send.status_code == 201, allowed_send.text

