from fastapi.testclient import TestClient

from app.main import app


def test_health_returns_service_status_as_json():
    # Arrange
    with TestClient(app) as client:
        # Act
        response = client.get("/health")

    # Assert
    assert response.status_code == 200
    assert response.headers["content-type"].split(";")[0] == "application/json"
    body = response.json()
    assert body["status"] == "ok"
    assert body["service"] == "SafeScan AI"


def test_health_rejects_post():
    # Arrange
    with TestClient(app) as client:
        # Act
        response = client.post("/health")

    # Assert
    assert response.status_code == 405
