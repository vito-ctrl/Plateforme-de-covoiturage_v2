package com.covoiturage.mapper;

import com.covoiturage.dto.conducteur.ConducteurRequestDto;
import com.covoiturage.dto.conducteur.ConducteurResponseDto;
import com.covoiturage.entity.Conducteur;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ConducteurMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "vehicules", ignore = true)
    @Mapping(target = "trajets", ignore = true)
    Conducteur toEntity(ConducteurRequestDto dto);

    ConducteurResponseDto toDto(Conducteur entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "vehicules", ignore = true)
    @Mapping(target = "trajets", ignore = true)
    void updateEntityFromDto(ConducteurRequestDto dto, @MappingTarget Conducteur entity);
}
