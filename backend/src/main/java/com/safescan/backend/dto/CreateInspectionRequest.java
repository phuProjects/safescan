package com.safescan.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateInspectionRequest (
    
    @NotBlank(message = "Package ID is required")
    @Size(max = 100, message = "Package ID cannot exceed 100 characters")
    String packageId,

    @NotBlank(message = "Image reference is required")
    @Size(max = 255, message = "Image reference is too long")
    String imagePath
) {}
