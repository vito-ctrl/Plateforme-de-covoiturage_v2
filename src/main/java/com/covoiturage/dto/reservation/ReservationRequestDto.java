package com.covoiturage.dto.reservation;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReservationRequestDto(
        @NotNull(message = "L'identifiant du passager est obligatoire")
        Long passagerId,

        @NotNull(message = "L'identifiant du trajet est obligatoire")
        Long trajetId,

        @NotNull(message = "L'identifiant du point de montée est obligatoire")
        Long pointMonteeId,

        @NotNull(message = "L'identifiant du point de descente est obligatoire")
        Long pointDescenteId,

        @NotNull(message = "Le nombre de places est obligatoire")
        @Min(value = 1, message = "Le nombre de places réservées doit être d'au moins 1")
        Integer nombrePlaces
) {
}
