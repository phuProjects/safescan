package com.safescan.backend.controller;

import com.safescan.backend.entity.Inspection;
import com.safescan.backend.entity.InspectionStatus;
import com.safescan.backend.exception.InspectionNotFoundException;
import com.safescan.backend.exception.InvalidStatusTransitionException;
import com.safescan.backend.service.InspectionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static com.safescan.backend.entity.InspectionStatus.*;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InspectionController.class)
class InspectionControllerTest {
    private static final String API = "/api/inspections";
    private static final String UPDATE = API + "/1/status";
    private static final String IMAGE = "private/scan.png";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private InspectionService service;

    private Inspection inspection(long id, InspectionStatus status) {
        Inspection inspection = new Inspection("PKG-001", IMAGE);
        ReflectionTestUtils.setField(inspection, "id", id);
        inspection.setStatus(status);
        return inspection;
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request)
                .andExpect(content().string(not(containsString(IMAGE))))
                .andExpect(jsonPath("$..imagePath").isEmpty());
    }

    private void expectError(MockHttpServletRequestBuilder request, HttpStatus expected) throws Exception {
        perform(request)
                .andExpect(status().is(expected.value()))
                .andExpect(jsonPath("$", aMapWithSize(5)))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(expected.value()))
                .andExpect(jsonPath("$.error").value(expected.getReasonPhrase()))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(result -> jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result));
    }

    @Test
    void createsInspection() throws Exception {
        when(service.createInspection("PKG-001", IMAGE)).thenReturn(inspection(1, PENDING));

        perform(post(API).contentType(APPLICATION_JSON).content("""
                {"packageId":"PKG-001","imagePath":"private/scan.png"}
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.packageId").value("PKG-001"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"imagePath\":\"a.png\"}",
        "{\"packageId\":\"  \",\"imagePath\":\"a.png\"}",
        "{\"packageId\":\"A\"}",
        "{\"packageId\":\"A\",\"imagePath\":\"  \"}",
        "{"
    })
    void rejectsInvalidCreation(String body) throws Exception {
        expectError(post(API).contentType(APPLICATION_JSON).content(body), HttpStatus.BAD_REQUEST);
        verifyNoInteractions(service);
    }

    @Test
    void rejectsOversizedFieldsIndependently() throws Exception {
        String template = "{\"packageId\":\"%s\",\"imagePath\":\"%s\"}";
        expectError(post(API).contentType(APPLICATION_JSON).content(template.formatted("X".repeat(101), IMAGE)),
                HttpStatus.BAD_REQUEST);
        expectError(post(API).contentType(APPLICATION_JSON).content(template.formatted("A", "x".repeat(256))),
                HttpStatus.BAD_REQUEST);
        verifyNoInteractions(service);
    }

    @Test
    void returnsAllInspections() throws Exception {
        when(service.getAllInspections()).thenReturn(List.of(inspection(1, PENDING), inspection(2, FLAGGED)));

        perform(get(API)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(1, 2)))
                .andExpect(jsonPath("$[1].status").value("FLAGGED"));
    }

    @Test
    void returnsEmptyArray() throws Exception {
        when(service.getAllInspections()).thenReturn(List.of());

        perform(get(API)).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void retrievesById() throws Exception {
        when(service.getInspectionById(1L)).thenReturn(inspection(1, PENDING));

        perform(get(API + "/1")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void reportsMissingInspection() throws Exception {
        when(service.getInspectionById(9L)).thenThrow(new InspectionNotFoundException(9L));

        expectError(get(API + "/9"), HttpStatus.NOT_FOUND);
    }

    @Test
    void filtersByStatus() throws Exception {
        when(service.getInspectionsByStatus(FLAGGED)).thenReturn(List.of(inspection(1, FLAGGED)));

        perform(get(API).param("status", "FLAGGED")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("FLAGGED"));
    }

    @Test
    void filtersByPackage() throws Exception {
        when(service.getInspectionsByPackageId("PKG-001")).thenReturn(List.of(inspection(1, PENDING)));

        perform(get(API).param("packageId", "PKG-001")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].packageId").value("PKG-001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UNKNOWN", "", " "})
    void rejectsInvalidStatusFilter(String status) throws Exception {
        expectError(get(API).param("status", status), HttpStatus.BAD_REQUEST);
        verifyNoInteractions(service);
    }

    @Test
    void rejectsInvalidPackageFilterWithoutLeakingExceptionDetails() throws Exception {
        when(service.getInspectionsByPackageId(" ")).thenThrow(new IllegalArgumentException(IMAGE));

        expectError(get(API).param("packageId", " "), HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsConflictingFilters() throws Exception {
        expectError(get(API).param("status", "FLAGGED").param("packageId", "A"), HttpStatus.BAD_REQUEST);
        verifyNoInteractions(service);
    }

    @Test
    void updatesStatus() throws Exception {
        when(service.updateInspectionStatus(1L, PROCESSING)).thenReturn(inspection(1, PROCESSING));

        perform(patch(UPDATE).contentType(APPLICATION_JSON).content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("PROCESSING"));
    }

    @Test
    void reportsConflictingTransition() throws Exception {
        when(service.updateInspectionStatus(1L, CLEARED))
                .thenThrow(new InvalidStatusTransitionException(PENDING, CLEARED));

        expectError(patch(UPDATE).contentType(APPLICATION_JSON).content("{\"status\":\"CLEARED\"}"),
                HttpStatus.CONFLICT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"status\":null}", "{\"status\":\"UNKNOWN\"}", "{bad"})
    void rejectsInvalidUpdate(String body) throws Exception {
        expectError(patch(UPDATE).contentType(APPLICATION_JSON).content(body), HttpStatus.BAD_REQUEST);
        verifyNoInteractions(service);
    }

    @Test
    void rejectsNonNumericIds() throws Exception {
        expectError(get(API + "/abc"), HttpStatus.BAD_REQUEST);
        expectError(patch(API + "/abc/status").contentType(APPLICATION_JSON)
                .content("{\"status\":\"PROCESSING\"}"), HttpStatus.BAD_REQUEST);
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void mapsInvalidIdErrors(long id) throws Exception {
        when(service.getInspectionById(id)).thenThrow(new IllegalArgumentException());

        expectError(get(API + "/" + id), HttpStatus.BAD_REQUEST);
    }
}
