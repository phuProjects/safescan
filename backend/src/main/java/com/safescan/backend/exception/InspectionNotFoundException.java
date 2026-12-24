package com.safescan.backend.exception;

public class InspectionNotFoundException extends RuntimeException {
    public InspectionNotFoundException(Long id) {
        super("Inspection with ID " + id + " was not found.");
    }
}
