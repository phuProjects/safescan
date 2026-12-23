package com.safescan.backend.repository;

import java.util.List;
import java.util.UUID;

import com.safescan.backend.entity.Inspection;
import com.safescan.backend.entity.InspectionStatus;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class InspectionRepositoryTest {

    @Autowired
    private InspectionRepository inspectionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndRetrieveInspection() {

        // Arrange
        Inspection inspection = new Inspection(
            "PKG-001",
            "scans/package001.png"
        );

        // Act
        Inspection saved = inspectionRepository.save(inspection);

        entityManager.flush();
        entityManager.clear();

        Inspection retrieved = inspectionRepository
                .findById(saved.getId())
                .orElseThrow();

        // Assert
        assertNotNull(retrieved.getId());
        assertEquals("PKG-001", retrieved.getPackageId());
        assertEquals("scans/package001.png", retrieved.getImagePath());
        assertEquals(InspectionStatus.PENDING, retrieved.getStatus());
        assertNotNull(retrieved.getCreatedAt());
        assertNotNull(retrieved.getUpdatedAt());
    }
    @Test
    void shouldFindInspectionsByStatus() {
    
        // Arrange
        Inspection first = new Inspection("PKG-001", "scan1.png");
        Inspection second = new Inspection("PKG-002", "scan2.png");
        Inspection third = new Inspection("PKG-003", "scan3.png");
    
        first.setStatus(InspectionStatus.FLAGGED);
        second.setStatus(InspectionStatus.FLAGGED);
        third.setStatus(InspectionStatus.CLEARED);
    
        inspectionRepository.saveAll(List.of(first, second, third));
    
        entityManager.flush();
        entityManager.clear();
    
        // Act
        List<Inspection> results =
            inspectionRepository.findByStatus(InspectionStatus.FLAGGED);
    
        // Assert
        assertTrue(results.stream()
            .anyMatch(i -> i.getId().equals(first.getId())));
    
        assertTrue(results.stream()
            .anyMatch(i -> i.getId().equals(second.getId())));
    
        assertTrue(results.stream()
            .allMatch(i -> i.getStatus() == InspectionStatus.FLAGGED));
    }
    @Test
    void shouldFindInspectionsByPackageId() {
    
        // Arrange
        String packageId = UUID.randomUUID().toString();
    
        Inspection first = new Inspection(packageId, "scan1.png");
        Inspection second = new Inspection(packageId, "scan2.png");
        Inspection third = new Inspection("PKG-002", "scan3.png");
    
        inspectionRepository.saveAll(List.of(first, second, third));
    
        entityManager.flush();
        entityManager.clear();
    
        // Act
        List<Inspection> results =
            inspectionRepository.findByPackageId(packageId);
    
        // Assert
        assertEquals(2, results.size());
    
        assertTrue(results.stream()
            .allMatch(i -> i.getPackageId().equals(packageId)));
    }
}