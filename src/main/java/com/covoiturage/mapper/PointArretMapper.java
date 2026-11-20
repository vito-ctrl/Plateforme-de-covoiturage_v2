package com.covoiturage.mapper;

import com.covoiturage.dto.pointarret.PointArretRequestDto;
import com.covoiturage.dto.pointarret.PointArretResponseDto;
import com.covoiturage.entity.PointArret;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PointArretMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "trajet", ignore = true)
    PointArret toEntity(PointArretRequestDto dto);

    PointArretResponseDto toDto(PointArret entity);
}
