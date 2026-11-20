package com.covoiturage.controller;

import com.covoiturage.dto.conducteur.ConducteurRequestDto;
import com.covoiturage.dto.conducteur.ConducteurResponseDto;
import com.covoiturage.dto.trajet.TrajetResponseDto;
import com.covoiturage.service.ConducteurService;
import com.covoiturage.service.TrajetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conducteurs")
@Tag(name = "Conducteurs", description = "Gestion des profils conducteurs")
public class ConducteurController {

    private final ConducteurService conducteurService;
    private final TrajetService trajetService;

    public ConducteurController(ConducteurService conducteurService, TrajetService trajetService) {
        this.conducteurService = conducteurService;
        this.trajetService = trajetService;
    }

    @PostMapping
    @Operation(summary = "Créer un nouveau profil conducteur")
    public ResponseEntity<ConducteurResponseDto> create(@Valid @RequestBody ConducteurRequestDto dto) {
        ConducteurResponseDto created = conducteurService.create(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter les informations d'un conducteur par ID")
    public ResponseEntity<ConducteurResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(conducteurService.getById(id));
    }

    @GetMapping
    @Operation(summary = "Consulter la liste paginée des conducteurs")
    public ResponseEntity<Page<ConducteurResponseDto>> getAll(
            @PageableDefault(size = 10, sort = "nom") Pageable pageable
    ) {
        return ResponseEntity.ok(conducteurService.getAll(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier le profil d'un conducteur")
    public ResponseEntity<ConducteurResponseDto> update(
            @PathVariable Long id,
            @Valid @RequestBody ConducteurRequestDto dto
    ) {
        return ResponseEntity.ok(conducteurService.update(id, dto));
    }

    @GetMapping("/recherche")
    @Operation(summary = "Rechercher des conducteurs par nom, prénom ou email")
    public ResponseEntity<List<ConducteurResponseDto>> search(@RequestParam String query) {
        return ResponseEntity.ok(conducteurService.search(query));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un profil conducteur")
    public void delete(@PathVariable Long id) {
        conducteurService.delete(id);
    }

    @GetMapping("/{id}/trajets")
    @Operation(summary = "Consulter les trajets d'un conducteur")
    public ResponseEntity<List<TrajetResponseDto>> getTrajets(@PathVariable Long id) {
        return ResponseEntity.ok(trajetService.getByConducteurId(id));
    }
}
