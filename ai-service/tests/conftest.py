from unittest.mock import patch

import pytest


@pytest.fixture(autouse=True)
def mock_load_model():
    """Replace the loader before any test starts the FastAPI lifespan."""
    with patch("app.main.load_model") as loader:
        yield loader
