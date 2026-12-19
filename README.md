# SafeScan

**Under development · Planning stage**

SafeScan is a full-stack project that will use computer vision to simulate automated package screening on publicly available X-ray images. The goal is to explore how an object detection model can support human review in a web application.

## Objectives

- Run object detection on package X-rays and show proposed labels, bounding boxes and confidence scores for review.
- Let users follow an inspection from submission through completion or failure.
- Store inspection records so users can revisit earlier results.
- Practice building and testing a full-stack system with a separate inference service.

## Planned technology stack

| Area | Technologies | Purpose |
| --- | --- | --- |
| Web interface | React, TypeScript | Submit images and review detections |
| Backend | Java 21, Spring Boot, Maven Wrapper | Coordinate inspections and build the backend with a consistent Maven version |
| Inference | Python, FastAPI, YOLOv8, PyTorch | Serve the detection model through an HTTP API |
| Communication | REST APIs, WebSockets | Exchange requests and results, and deliver live status updates |
| Storage | PostgreSQL | Persist inspection metadata and results |
| Local development | Docker, Docker Compose | Run services together in a reproducible environment |
| Continuous integration | GitHub Actions | Automate builds and tests |
| Future deployment | AWS | Host the application once deployment requirements are defined |

## Planned architecture

SafeScan will use a monorepo so changes to the frontend, backend and inference service can be reviewed together.

1. The React client will submit an inspection request to Spring Boot over REST.
2. Spring Boot will record the request in PostgreSQL and send the image to the FastAPI service.
3. The Python service will run YOLOv8 using PyTorch and return detections to Spring Boot.
4. Spring Boot will store the outcome and notify the client over WebSockets. The client will retrieve results through REST for display.

Keeping inference in Python lets the model use its native libraries while Java handles the inspection workflow. The extra service introduces network failures, so the backend will need to handle timeouts and report failed inspections clearly.

## Development status

The repository is being prepared for development. Application code, model integration, automated tests and deployment are still planned. No detection accuracy or latency measurements are available. SafeScan is an educational simulation intended for use with public imagery.
