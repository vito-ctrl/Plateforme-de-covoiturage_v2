package com.covoiturage.dto.reservation;

import com.covoiturage.dto.passager.PassagerResponseDto;
import com.covoiturage.dto.pointarret.PointArretResponseDto;
import com.covoiturage.enums.StatutReservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReservationResponseDto(
        Long id,
        PassagerResponseDto passager,
        Long trajetId,
        PointArretResponseDto pointMontee,
        PointArretResponseDto pointDescente,
        Integer nombrePlaces,
        BigDecimal montantTotal,
        LocalDateTime dateReservation,
        StatutReservation statut
) {
}
