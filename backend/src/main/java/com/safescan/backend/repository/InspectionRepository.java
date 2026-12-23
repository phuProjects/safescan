package com.safescan.backend.repository;

import com.safescan.backend.entity.Inspection;
import com.safescan.backend.entity.InspectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InspectionRepository
        extends JpaRepository<Inspection, Long> {

    List<Inspection> findByStatus(InspectionStatus status);

    List<Inspection> findByPackageId(String packageId);
}