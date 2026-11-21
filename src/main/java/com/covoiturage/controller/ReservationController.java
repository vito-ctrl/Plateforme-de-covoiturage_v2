package com.covoiturage.controller;

import com.covoiturage.dto.reservation.ReservationRequestDto;
import com.covoiturage.dto.reservation.ReservationResponseDto;
import com.covoiturage.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations", description = "Gestion des réservations de places")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @Operation(summary = "Réserver des places sur un segment de trajet")
    public ResponseEntity<ReservationResponseDto> create(@Valid @RequestBody ReservationRequestDto dto) {
        ReservationResponseDto created = reservationService.create(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter le détail d'une réservation par son ID")
    public ResponseEntity<ReservationResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(reservationService.getById(id));
    }

    @GetMapping("/passager/{passagerId}")
    @Operation(summary = "Consulter l'historique des réservations d'un passager")
    public ResponseEntity<List<ReservationResponseDto>> getByPassagerId(@PathVariable Long passagerId) {
        return ResponseEntity.ok(reservationService.getByPassagerId(passagerId));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Annuler une réservation (au plus tard 24h avant le départ)")
    public void annuler(
            @PathVariable Long id,
            @RequestParam Long passagerId
    ) {
        reservationService.annuler(id, passagerId);
    }
}
