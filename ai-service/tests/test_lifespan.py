from fastapi.testclient import TestClient

from app.main import app


def test_model_loads_once_per_lifespan_and_is_removed_on_shutdown(mock_load_model):
    # Run twice to verify a restart loads a fresh model.
    for lifespan_number in (1, 2):
        # Arrange
        fake_model = object()
        mock_load_model.return_value = fake_model

        # Act: entering the context runs startup before the first request.
        with TestClient(app) as client:
            assert app.state.model is fake_model

            client.get("/health")
            client.get("/health")

            # Assert: both requests shared the startup model.
            assert app.state.model is fake_model
            assert mock_load_model.call_count == lifespan_number

        # Exiting the context runs shutdown.
        assert not hasattr(app.state, "model")
        assert mock_load_model.call_count == lifespan_number
