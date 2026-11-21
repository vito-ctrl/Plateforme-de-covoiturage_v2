package com.covoiturage.controller;

import com.covoiturage.dto.passager.PassagerRequestDto;
import com.covoiturage.dto.passager.PassagerResponseDto;
import com.covoiturage.dto.reservation.ReservationResponseDto;
import com.covoiturage.service.PassagerService;
import com.covoiturage.service.ReservationService;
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
@RequestMapping("/api/passagers")
@Tag(name = "Passagers", description = "Gestion des profils passagers")
public class PassagerController {

    private final PassagerService passagerService;
    private final ReservationService reservationService;

    public PassagerController(PassagerService passagerService, ReservationService reservationService) {
        this.passagerService = passagerService;
        this.reservationService = reservationService;
    }

    @PostMapping
    @Operation(summary = "Créer un nouveau profil passager")
    public ResponseEntity<PassagerResponseDto> create(@Valid @RequestBody PassagerRequestDto dto) {
        PassagerResponseDto created = passagerService.create(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter les informations d'un passager par ID")
    public ResponseEntity<PassagerResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(passagerService.getById(id));
    }

    @GetMapping
    @Operation(summary = "Consulter la liste paginée des passagers")
    public ResponseEntity<Page<PassagerResponseDto>> getAll(
            @PageableDefault(size = 10, sort = "nom") Pageable pageable
    ) {
        return ResponseEntity.ok(passagerService.getAll(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier le profil d'un passager")
    public ResponseEntity<PassagerResponseDto> update(
            @PathVariable Long id,
            @Valid @RequestBody PassagerRequestDto dto
    ) {
        return ResponseEntity.ok(passagerService.update(id, dto));
    }

    @GetMapping("/email/{email}")
    @Operation(summary = "Rechercher un passager par son email")
    public ResponseEntity<PassagerResponseDto> getByEmail(@PathVariable String email) {
        return ResponseEntity.ok(passagerService.getByEmail(email));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un profil passager")
    public void delete(@PathVariable Long id) {
        passagerService.delete(id);
    }

    @GetMapping("/{id}/reservations")
    @Operation(summary = "Consulter l'historique des réservations d'un passager")
    public ResponseEntity<List<ReservationResponseDto>> getReservations(@PathVariable Long id) {
        return ResponseEntity.ok(reservationService.getByPassagerId(id));
    }
}
