package com.covoiturage.dto.pointarret;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PointArretResponseDto(
        Long id,
        String ville,
        Integer ordre,
        LocalDateTime heurePassage,
        BigDecimal prixDepuisDepart
) {
}
