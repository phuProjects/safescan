from contextlib import asynccontextmanager
from fastapi import FastAPI
from app.model import load_model

@asynccontextmanager
async def lifespan(app: FastAPI):
    # Startup
    app.state.model = load_model()

    yield

    # Shutdown
    del app.state.model

app = FastAPI(lifespan=lifespan)

@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "SafeScan AI"
    }