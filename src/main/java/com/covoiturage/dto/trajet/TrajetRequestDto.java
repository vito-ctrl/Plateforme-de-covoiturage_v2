package com.covoiturage.dto.trajet;

import com.covoiturage.dto.pointarret.PointArretRequestDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TrajetRequestDto(
        @NotNull(message = "L'identifiant du conducteur est obligatoire")
        Long conducteurId,

        @NotNull(message = "L'identifiant du véhicule est obligatoire")
        Long vehiculeId,

        @NotNull(message = "Le nombre de places proposées est obligatoire")
        @Min(value = 1, message = "Le nombre de places proposées doit être d'au moins 1")
        Integer placesProposees,

        @NotEmpty(message = "Le trajet doit comporter des points d'arrêt")
        @Size(min = 2, message = "Un trajet doit comporter au moins 2 points d'arrêt (départ et arrivée)")
        List<@Valid PointArretRequestDto> pointsArret
) {
}
