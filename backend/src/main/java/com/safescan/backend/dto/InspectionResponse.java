package com.safescan.backend.dto;

import com.safescan.backend.entity.Inspection;
import com.safescan.backend.entity.InspectionStatus;


import java.time.Instant;

public record InspectionResponse (
    Long id,
    String packageId,
    InspectionStatus status,
    Instant createdAt,
    Instant updatedAt

) {

    public static InspectionResponse from(Inspection inspection) {
        return new InspectionResponse(
            inspection.getId(),
            inspection.getPackageId(),
            inspection.getStatus(),
            inspection.getCreatedAt(),
            inspection.getUpdatedAt()
        );
    }
}
