package com.safescan.backend.controller;

import com.safescan.backend.dto.CreateInspectionRequest;
import com.safescan.backend.dto.InspectionResponse;
import com.safescan.backend.dto.UpdateInspectionStatusRequest;
import com.safescan.backend.entity.Inspection;
import com.safescan.backend.entity.InspectionStatus;
import com.safescan.backend.service.InspectionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inspections")
public class InspectionController {

    private final InspectionService inspectionService;

    public InspectionController(InspectionService inspectionService) {
        this.inspectionService = inspectionService;
    }

    @PostMapping
    public ResponseEntity<InspectionResponse> createInspection(
            @Valid @RequestBody CreateInspectionRequest request) {

        Inspection inspection = inspectionService.createInspection(
            request.packageId(),
            request.imagePath()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(InspectionResponse.from(inspection));
    }

    @GetMapping
    public List<InspectionResponse> getInspections(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String packageId) {
        if (status != null && packageId != null) {
            throw new IllegalArgumentException("Use either status or packageId.");
        }

        List<Inspection> inspections;
        if (status != null) {
            inspections = inspectionService.getInspectionsByStatus(InspectionStatus.valueOf(status));
        } else if (packageId != null) {
            inspections = inspectionService.getInspectionsByPackageId(packageId);
        } else {
            inspections = inspectionService.getAllInspections();
        }
        return inspections.stream().map(InspectionResponse::from).toList();
    }

    @GetMapping("/{id}")
    public InspectionResponse getInspection(@PathVariable Long id) {
        return InspectionResponse.from(inspectionService.getInspectionById(id));
    }

    /**
     * Local prototype testing only. Before deployment, require authentication,
     * authorize operators, and define which updates are controlled by AI.
     */
    @PatchMapping("/{id}/status")
    public InspectionResponse updateStatus(@PathVariable Long id,
            @Valid @RequestBody UpdateInspectionStatusRequest request) {
        return InspectionResponse.from(inspectionService.updateInspectionStatus(id, request.status()));
    }
}
