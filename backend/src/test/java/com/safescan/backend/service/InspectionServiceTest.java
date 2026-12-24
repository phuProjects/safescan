package com.safescan.backend.service;

import com.safescan.backend.entity.Inspection;
import com.safescan.backend.entity.InspectionStatus;
import com.safescan.backend.exception.InspectionNotFoundException;
import com.safescan.backend.exception.InvalidStatusTransitionException;
import com.safescan.backend.repository.InspectionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.safescan.backend.entity.InspectionStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InspectionServiceTest {
    @Mock
    private InspectionRepository repository;
    private InspectionService service;

    @BeforeEach
    void setUp() {
        service = new InspectionService(repository);
    }

    @Test
    void createsPendingInspectionsForTheSamePackage() {
        String packageId = "X".repeat(100);
        when(repository.save(any(Inspection.class))).thenAnswer(call -> call.getArgument(0));

        Inspection first = service.createInspection(packageId, "first.png");
        Inspection second = service.createInspection(packageId, "second.png");

        assertNotSame(first, second);
        assertEquals(packageId, first.getPackageId());
        assertEquals(packageId, second.getPackageId());
        assertEquals("first.png", first.getImagePath());
        assertEquals("second.png", second.getImagePath());
        assertEquals(PENDING, first.getStatus());
        assertEquals(PENDING, second.getStatus());
        verify(repository).save(first);
        verify(repository).save(second);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t"})
    void rejectsBlankPackageIds(String packageId) {
        assertInvalidPackageId(packageId);
    }

    @Test
    void rejectsOversizedPackageIds() {
        assertInvalidPackageId("X".repeat(101));
    }

    private void assertInvalidPackageId(String packageId) {
        assertThrows(IllegalArgumentException.class, () -> service.createInspection(packageId, "a.png"));
        assertThrows(IllegalArgumentException.class, () -> service.getInspectionsByPackageId(packageId));
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t"})
    void rejectsInvalidImagePaths(String path) {
        assertThrows(IllegalArgumentException.class, () -> service.createInspection("A", path));
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -1})
    void rejectsInvalidIdsBeforeLookup(Long id) {
        assertThrows(IllegalArgumentException.class, () -> service.getInspectionById(id));
        assertThrows(IllegalArgumentException.class, () -> service.updateInspectionStatus(id, PROCESSING));
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsNullStatuses() {
        assertThrows(IllegalArgumentException.class, () -> service.getInspectionsByStatus(null));
        assertThrows(IllegalArgumentException.class, () -> service.updateInspectionStatus(1L, null));
        verifyNoInteractions(repository);
    }

    @Test
    void retrievesById() {
        Inspection inspection = new Inspection("A", "a.png");
        when(repository.findById(1L)).thenReturn(Optional.of(inspection));

        Inspection result = service.getInspectionById(1L);

        assertSame(inspection, result);
    }

    @Test
    void missingInspectionFailsLookupAndUpdate() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        var error = assertThrows(InspectionNotFoundException.class, () -> service.getInspectionById(42L));
        assertThrows(InspectionNotFoundException.class, () -> service.updateInspectionStatus(42L, PROCESSING));

        assertTrue(error.getMessage().contains("42"));
        verify(repository, never()).save(any());
    }

    @Test
    void retrievesByStatus() {
        var expected = List.of(new Inspection("A", "a.png"));
        when(repository.findByStatus(PENDING)).thenReturn(expected);

        var results = service.getInspectionsByStatus(PENDING);

        assertEquals(expected, results);
    }

    @Test
    void retrievesRepeatedPackageIds() {
        var expected = List.of(new Inspection("A", "a.png"), new Inspection("A", "b.png"));
        when(repository.findByPackageId("A")).thenReturn(expected);

        var results = service.getInspectionsByPackageId("A");

        assertEquals(expected, results);
    }

    @Test
    void retrievesAllInspections() {
        var expected = List.of(new Inspection("A", "a.png"), new Inspection("B", "b.png"));
        when(repository.findAll()).thenReturn(expected);

        var results = service.getAllInspections();

        assertEquals(expected, results);
    }

    @ParameterizedTest
    @CsvSource({
        "PENDING, PROCESSING",
        "PROCESSING, FLAGGED",
        "PROCESSING, CLEARED",
        "PROCESSING, FAILED",
        "FLAGGED, CLEARED",
        "FAILED, PENDING"
    })
    void savesAllowedTransition(InspectionStatus from, InspectionStatus to) {
        Inspection inspection = givenInspection(from);
        when(repository.save(inspection)).thenReturn(inspection);

        Inspection result = service.updateInspectionStatus(1L, to);

        assertSame(inspection, result);
        assertEquals(to, result.getStatus());
        verify(repository).save(inspection);
    }

    @ParameterizedTest
    @CsvSource({
        "PENDING, PENDING", "PENDING, FLAGGED", "PENDING, CLEARED", "PENDING, FAILED",
        "PROCESSING, PENDING", "PROCESSING, PROCESSING",
        "FLAGGED, PENDING", "FLAGGED, PROCESSING", "FLAGGED, FLAGGED", "FLAGGED, FAILED",
        "FAILED, PROCESSING", "FAILED, FLAGGED", "FAILED, CLEARED", "FAILED, FAILED",
        "CLEARED, PENDING", "CLEARED, PROCESSING", "CLEARED, FLAGGED", "CLEARED, CLEARED", "CLEARED, FAILED"
    })
    void rejectsTransitionWithoutChangingInspection(InspectionStatus from, InspectionStatus to) {
        Inspection inspection = givenInspection(from);

        var error = assertThrows(InvalidStatusTransitionException.class,
                () -> service.updateInspectionStatus(1L, to));

        assertTrue(error.getMessage().contains(from.name()));
        assertTrue(error.getMessage().contains(to.name()));
        assertEquals(from, inspection.getStatus());
        verify(repository, never()).save(any());
    }

    private Inspection givenInspection(InspectionStatus status) {
        Inspection inspection = new Inspection("A", "a.png");
        inspection.setStatus(status);
        when(repository.findById(1L)).thenReturn(Optional.of(inspection));
        return inspection;
    }
}
