package com.covoiturage.mapper;

import com.covoiturage.dto.vehicule.VehiculeRequestDto;
import com.covoiturage.dto.vehicule.VehiculeResponseDto;
import com.covoiturage.entity.Vehicule;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface VehiculeMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conducteur", ignore = true)
    @Mapping(target = "trajets", ignore = true)
    Vehicule toEntity(VehiculeRequestDto dto);

    @Mapping(target = "conducteurId", source = "conducteur.id")
    @Mapping(target = "conducteurNomComplet", expression = "java(entity.getConducteur() != null ? entity.getConducteur().getPrenom() + \" \" + entity.getConducteur().getNom() : null)")
    VehiculeResponseDto toDto(Vehicule entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "conducteur", ignore = true)
    @Mapping(target = "trajets", ignore = true)
    void updateEntityFromDto(VehiculeRequestDto dto, @MappingTarget Vehicule entity);
}
