package com.pharma.pharmserv.Controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.pharma.pharmserv.DTO.Request.PharmaRequest;
import com.pharma.pharmserv.DTO.Request.PharmaUpdateRequest;
import com.pharma.pharmserv.DTO.Response.PharmaResponse;
import com.pharma.pharmserv.Services.PharmaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping(path = "/ms/pharma")
@Tag(name = "Pharma", description = "APIs for managing pharmaceutical entries")
public class PharmaController {

    @Autowired
    private PharmaService pharmaService;

    @PostMapping(path = "/add-pharma-entry")
    @Operation(summary = "Add a new pharmaceutical entry", description = "Creates a new pharmaceutical record for a specific user.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Entry created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<Map<String, String>> addPharmaEntry(@Valid @RequestBody PharmaRequest request) {
        String message = pharmaService.addNewPharmaEntry(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", message));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(path = "/get-all-pharma-entries")
    @Operation(summary = "Get all pharmaceutical entries", description = "Returns all pharmaceutical entries stored in the system.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Entries retrieved successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> getAllPharmaEntries(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "Page must be at least 1") int page,

            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot be more than 100") int size,

            @RequestParam(required = false) String search) {
        Page<PharmaResponse> pharmaPage = pharmaService.getAllPharmaEntries(page, size, search);
        return ResponseEntity.ok(pharmaPage);
    }

    @GetMapping("/get-user-pharma-entries")
    @Operation(summary = "Get pharmaceutical entries by user", description = "Returns all pharmaceutical entries belonging to a specific user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Entries retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> getPharmaEntriesByUser(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "Page must be at least 1") int page,

            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be at least 1") @Max(value = 100, message = "Size cannot be more than 100") int size,

            @RequestParam(required = false) String search) {
        Page<PharmaResponse> pharmaPage = pharmaService.getPharmaEntriesByUser(page, size, search);
        return ResponseEntity.ok(pharmaPage);
    }

    @PatchMapping(path = "/update-pharma-entry/{pharmaId}")
    @Operation(summary = "Update pharmaceutical entry", description = "Updates an existing pharmaceutical entry belonging to a user.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Entry updated successfully"),
            @ApiResponse(responseCode = "404", description = "Entry not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> updateUser(
            @Parameter(description = "Pharmaceutical Entry ID", example = "55") @PathVariable Integer pharmaId,
            @Valid @RequestBody PharmaUpdateRequest pharmaDetails) {
        pharmaService.updatePharmaEntry(pharmaId, pharmaDetails);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(path = "/delete-pharma-entry/{pharmaId}")
    @Operation(summary = "Delete pharmaceutical entry", description = "Deletes a pharmaceutical entry for a given user.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Entry deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Entry not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<?> deletePharmaEntriesByUser(
            @Parameter(description = "Pharmaceutical Entry ID", example = "55") @PathVariable Integer pharmaId) {
        pharmaService.deletePharmaEntry(pharmaId);
        return ResponseEntity.noContent().build();
    }

}
