package com.covoiturage.dto.trajet;

import com.covoiturage.dto.conducteur.ConducteurResponseDto;
import com.covoiturage.dto.pointarret.PointArretResponseDto;
import com.covoiturage.dto.vehicule.VehiculeResponseDto;
import com.covoiturage.enums.StatutTrajet;

import java.time.LocalDateTime;
import java.util.List;

public record TrajetResponseDto(
        Long id,
        ConducteurResponseDto conducteur,
        VehiculeResponseDto vehicule,
        String villeDepart,
        String villeArrivee,
        LocalDateTime dateDepart,
        Integer placesProposees,
        Integer placesRestantes,
        StatutTrajet statut,
        List<PointArretResponseDto> pointsArret
) {
}
