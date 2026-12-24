package com.safescan.backend.service;

import com.safescan.backend.entity.Inspection;
import com.safescan.backend.entity.InspectionStatus;
import com.safescan.backend.exception.InspectionNotFoundException;
import com.safescan.backend.exception.InvalidStatusTransitionException;
import com.safescan.backend.repository.InspectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class InspectionService {
    private final InspectionRepository repository;

    public InspectionService(InspectionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Inspection createInspection(String packageId, String imagePath) {
        validatePackageId(packageId);
        if (imagePath == null || imagePath.isBlank()) {
            throw new IllegalArgumentException("Image path must not be blank.");
        }
        return repository.save(new Inspection(packageId, imagePath));
    }

    public Inspection getInspectionById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Inspection ID must be positive.");
        }
        return repository.findById(id)
                .orElseThrow(() -> new InspectionNotFoundException(id));
    }

    public List<Inspection> getAllInspections() {
        return repository.findAll();
    }

    public List<Inspection> getInspectionsByStatus(InspectionStatus status) {
        validateStatus(status);
        return repository.findByStatus(status);
    }

    public List<Inspection> getInspectionsByPackageId(String packageId) {
        validatePackageId(packageId);
        return repository.findByPackageId(packageId);
    }

    @Transactional
    public Inspection updateInspectionStatus(Long id, InspectionStatus newStatus) {
        validateStatus(newStatus);
        Inspection inspection = getInspectionById(id);
        validateTransition(inspection.getStatus(), newStatus);
        inspection.setStatus(newStatus);
        return repository.save(inspection);
    }

    private static void validatePackageId(String packageId) {
        if (packageId == null || packageId.isBlank()) {
            throw new IllegalArgumentException("Package ID must not be blank.");
        }
        if (packageId.codePointCount(0, packageId.length()) > 100) {
            throw new IllegalArgumentException("Package ID cannot exceed 100 characters.");
        }
    }

    private static void validateStatus(InspectionStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Inspection status must not be null.");
        }
    }

    private static void validateTransition(InspectionStatus from, InspectionStatus to) {
        boolean allowed = switch (from) {
            case PENDING -> to == InspectionStatus.PROCESSING;
            case PROCESSING -> to == InspectionStatus.FLAGGED
                    || to == InspectionStatus.CLEARED
                    || to == InspectionStatus.FAILED;
            case FLAGGED -> to == InspectionStatus.CLEARED;
            case FAILED -> to == InspectionStatus.PENDING;
            case CLEARED -> false;
        };
        if (!allowed) {
            throw new InvalidStatusTransitionException(from, to);
        }
    }
}
