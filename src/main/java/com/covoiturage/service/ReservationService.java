package com.covoiturage.service;

import com.covoiturage.dto.reservation.ReservationRequestDto;
import com.covoiturage.dto.reservation.ReservationResponseDto;

import java.util.List;

public interface ReservationService {

    ReservationResponseDto create(ReservationRequestDto dto);

    ReservationResponseDto getById(Long id);

    List<ReservationResponseDto> getByPassagerId(Long passagerId);

    void annuler(Long reservationId, Long passagerId);
}
