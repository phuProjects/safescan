package com.safescan.backend.dto;

import com.safescan.backend.entity.InspectionStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateInspectionStatusRequest(
        @NotNull(message = "Status is required") InspectionStatus status
) {}
