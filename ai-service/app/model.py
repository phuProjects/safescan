from pathlib import Path

import torch
from ultralytics import YOLO

# Locate the model file
MODEL_PATH = Path(__file__).resolve().parent.parent / "models" / "pidray.pt"

# Load the model
def load_model():

    # Use GPU, else use CPU
    device = "cuda" if torch.cuda.is_available() else "cpu"

    model = YOLO(str(MODEL_PATH))
    model.to(device)

    print(f"Model loaded on {device}")

    return model