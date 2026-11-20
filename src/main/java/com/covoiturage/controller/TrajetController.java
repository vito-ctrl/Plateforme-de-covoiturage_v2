package com.covoiturage.controller;

import com.covoiturage.dto.reservation.ReservationResponseDto;
import com.covoiturage.dto.trajet.TrajetRequestDto;
import com.covoiturage.dto.trajet.TrajetResponseDto;
import com.covoiturage.dto.trajet.TrajetSearchResponseDto;
import com.covoiturage.service.TrajetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/trajets")
@Tag(name = "Trajets", description = "Publication, recherche et gestion des trajets multi-étapes")
public class TrajetController {

    private final TrajetService trajetService;

    public TrajetController(TrajetService trajetService) {
        this.trajetService = trajetService;
    }

    @PostMapping
    @Operation(summary = "Publier un nouveau trajet avec ses points d'arrêt")
    public ResponseEntity<TrajetResponseDto> create(@Valid @RequestBody TrajetRequestDto dto) {
        TrajetResponseDto created = trajetService.create(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter le détail d'un trajet par ID")
    public ResponseEntity<TrajetResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(trajetService.getById(id));
    }

    @GetMapping("/recherche")
    @Operation(summary = "Rechercher des trajets disponibles entre deux villes à une date donnée")
    public ResponseEntity<Page<TrajetSearchResponseDto>> search(
            @RequestParam String villeDepart,
            @RequestParam String villeArrivee,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) BigDecimal prixMax,
            @PageableDefault(size = 10) Pageable pageable
    ) {
        return ResponseEntity.ok(trajetService.search(villeDepart, villeArrivee, date, prixMax, pageable));
    }

    @GetMapping("/{id}/reservations")
    @Operation(summary = "Consulter les réservations d'un trajet (réservé au conducteur propriétaire)")
    public ResponseEntity<List<ReservationResponseDto>> getReservations(
            @PathVariable Long id,
            @RequestParam Long conducteurId
    ) {
        return ResponseEntity.ok(trajetService.getReservations(id, conducteurId));
    }

    @PatchMapping("/{id}/terminer")
    @Operation(summary = "Marquer un trajet comme terminé (conducteur propriétaire, après heure de départ)")
    public ResponseEntity<TrajetResponseDto> terminer(
            @PathVariable Long id,
            @RequestParam Long conducteurId
    ) {
        return ResponseEntity.ok(trajetService.terminerTrajet(id, conducteurId));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Annuler un trajet et toutes ses réservations (conducteur propriétaire)")
    public void annuler(
            @PathVariable Long id,
            @RequestParam Long conducteurId
    ) {
        trajetService.annulerTrajet(id, conducteurId);
    }

    @GetMapping("/conducteur/{conducteurId}")
    @Operation(summary = "Lister tous les trajets publiés par un conducteur")
    public ResponseEntity<List<TrajetResponseDto>> getByConducteurId(@PathVariable Long conducteurId) {
        return ResponseEntity.ok(trajetService.getByConducteurId(conducteurId));
    }
}
