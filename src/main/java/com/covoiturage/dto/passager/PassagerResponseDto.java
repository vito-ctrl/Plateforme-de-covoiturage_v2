package com.covoiturage.dto.passager;

public record PassagerResponseDto(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone
) {
}
