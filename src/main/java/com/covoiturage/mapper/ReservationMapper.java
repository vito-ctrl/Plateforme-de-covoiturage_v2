package com.covoiturage.mapper;

import com.covoiturage.dto.reservation.ReservationResponseDto;
import com.covoiturage.entity.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {PassagerMapper.class, PointArretMapper.class})
public interface ReservationMapper {

    @Mapping(target = "trajetId", source = "trajet.id")
    ReservationResponseDto toDto(Reservation entity);
}
