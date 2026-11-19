package com.covoiturage.controller;

import com.covoiturage.dto.vehicule.VehiculeRequestDto;
import com.covoiturage.dto.vehicule.VehiculeResponseDto;
import com.covoiturage.service.VehiculeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vehicules")
@Tag(name = "Véhicules", description = "Gestion des véhicules des conducteurs")
public class VehiculeController {

    private final VehiculeService vehiculeService;

    public VehiculeController(VehiculeService vehiculeService) {
        this.vehiculeService = vehiculeService;
    }

    @PostMapping
    @Operation(summary = "Ajouter un nouveau véhicule pour un conducteur")
    public ResponseEntity<VehiculeResponseDto> create(@Valid @RequestBody VehiculeRequestDto dto) {
        VehiculeResponseDto created = vehiculeService.create(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter les informations d'un véhicule par son ID")
    public ResponseEntity<VehiculeResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(vehiculeService.getById(id));
    }

    @GetMapping("/conducteur/{conducteurId}")
    @Operation(summary = "Lister les véhicules d'un conducteur")
    public ResponseEntity<List<VehiculeResponseDto>> getByConducteurId(@PathVariable Long conducteurId) {
        return ResponseEntity.ok(vehiculeService.getByConducteurId(conducteurId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier les informations d'un véhicule")
    public ResponseEntity<VehiculeResponseDto> update(
            @PathVariable Long id,
            @Valid @RequestBody VehiculeRequestDto dto
    ) {
        return ResponseEntity.ok(vehiculeService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un véhicule non associé à des trajets")
    public void delete(@PathVariable Long id) {
        vehiculeService.delete(id);
    }
}
