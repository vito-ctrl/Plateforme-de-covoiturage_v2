package com.covoiturage.mapper;

import com.covoiturage.dto.passager.PassagerRequestDto;
import com.covoiturage.dto.passager.PassagerResponseDto;
import com.covoiturage.entity.Passager;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface PassagerMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "reservations", ignore = true)
    Passager toEntity(PassagerRequestDto dto);

    PassagerResponseDto toDto(Passager entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "reservations", ignore = true)
    void updateEntityFromDto(PassagerRequestDto dto, @MappingTarget Passager entity);
}
