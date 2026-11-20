package com.covoiturage.service;

import com.covoiturage.dto.reservation.ReservationResponseDto;
import com.covoiturage.dto.trajet.TrajetRequestDto;
import com.covoiturage.dto.trajet.TrajetResponseDto;
import com.covoiturage.dto.trajet.TrajetSearchResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface TrajetService {

    TrajetResponseDto create(TrajetRequestDto dto);

    TrajetResponseDto getById(Long id);

    Page<TrajetSearchResponseDto> search(String villeDepart, String villeArrivee, LocalDate date, BigDecimal prixMax, Pageable pageable);

    List<ReservationResponseDto> getReservations(Long trajetId, Long conducteurId);

    TrajetResponseDto terminerTrajet(Long trajetId, Long conducteurId);

    void annulerTrajet(Long trajetId, Long conducteurId);

    List<TrajetResponseDto> getByConducteurId(Long conducteurId);
}
