package com.covoiturage.dto.pointarret;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PointArretRequestDto(
        @NotBlank(message = "Le nom de la ville est obligatoire")
        String ville,

        @NotNull(message = "L'ordre du point d'arrêt est obligatoire")
        @Min(value = 0, message = "L'ordre doit être supérieur ou égal à 0")
        Integer ordre,

        @NotNull(message = "L'heure de passage est obligatoire")
        LocalDateTime heurePassage,

        @NotNull(message = "Le prix depuis le départ est obligatoire")
        @DecimalMin(value = "0.0", inclusive = true, message = "Le prix depuis le départ doit être positif ou nul")
        BigDecimal prixDepuisDepart
) {
}
