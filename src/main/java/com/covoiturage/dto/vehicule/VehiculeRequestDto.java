package com.covoiturage.dto.vehicule;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VehiculeRequestDto(
        @NotBlank(message = "La marque est obligatoire")
        @Size(max = 50, message = "La marque ne doit pas dépasser 50 caractères")
        String marque,

        @NotBlank(message = "Le modèle est obligatoire")
        @Size(max = 50, message = "Le modèle ne doit pas dépasser 50 caractères")
        String modele,

        @NotBlank(message = "L'immatriculation est obligatoire")
        @Size(max = 30, message = "L'immatriculation ne doit pas dépasser 30 caractères")
        String immatriculation,

        @Size(max = 30, message = "La couleur ne doit pas dépasser 30 caractères")
        String couleur,

        @NotNull(message = "La capacité est obligatoire")
        @Min(value = 1, message = "La capacité minimale est de 1 place passager")
        @Max(value = 8, message = "La capacité maximale est de 8 places passagers")
        Integer capacite,

        @NotNull(message = "L'identifiant du conducteur propriétaire est obligatoire")
        Long conducteurId
) {
}
