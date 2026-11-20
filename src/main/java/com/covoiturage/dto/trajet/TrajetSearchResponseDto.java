package com.covoiturage.dto.trajet;

import com.covoiturage.dto.conducteur.ConducteurResponseDto;
import com.covoiturage.dto.pointarret.PointArretResponseDto;
import com.covoiturage.dto.vehicule.VehiculeResponseDto;
import com.covoiturage.enums.StatutTrajet;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record TrajetSearchResponseDto(
        Long trajetId,
        ConducteurResponseDto conducteur,
        VehiculeResponseDto vehicule,
        String villeDepart,
        String villeArrivee,
        LocalDateTime heureDepart,
        LocalDateTime heureArrivee,
        BigDecimal prixSegment,
        Integer placesRestantes,
        StatutTrajet statut,
        List<PointArretResponseDto> pointsArret
) {
}
