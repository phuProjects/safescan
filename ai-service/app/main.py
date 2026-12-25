from fastapi import FastAPI

app = FastAPI(
    title="SafeScan AI Service",
    description="X-ray image analysis and object detection service",
    version="0.1.0"
)

@app.get("/health")
def health():
    return {
        "status": "ok",
        "service": "SafeScan AI"
    }