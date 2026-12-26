from ultralytics import YOLO
import torch

device = "cuda" if torch.cuda.is_available() else "cpu"

print(f"Using device: {device}")

model = YOLO("models/pidray.pt")

results = model.predict(
    source="samples/scan001.png",
    device=device,
    conf=0.25,
    imgsz=640
)

for result in results:
    for box in result.boxes:
        class_id = int(box.cls.item())
        label = result.names[class_id]
        confidence = box.conf.item()
        coordinates = box.xyxy[0].tolist()

        print(f"Object: {label}")
        print(f"Confidence: {confidence:.2%}")
        print(f"Bounding box: {coordinates}")

    result.save(filename="outputs/scan001_detected.png")