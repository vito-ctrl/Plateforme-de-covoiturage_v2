package com.covoiturage.mapper;

import com.covoiturage.dto.trajet.TrajetResponseDto;
import com.covoiturage.entity.Trajet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {ConducteurMapper.class, VehiculeMapper.class, PointArretMapper.class})
public interface TrajetMapper {

    @Mapping(target = "placesRestantes", expression = "java(entity.getPlacesRestantes())")
    TrajetResponseDto toDto(Trajet entity);
}
