package com.covoiturage.service;

import com.covoiturage.dto.vehicule.VehiculeRequestDto;
import com.covoiturage.dto.vehicule.VehiculeResponseDto;

import java.util.List;

public interface VehiculeService {

    VehiculeResponseDto create(VehiculeRequestDto dto);

    VehiculeResponseDto getById(Long id);

    List<VehiculeResponseDto> getByConducteurId(Long conducteurId);

    VehiculeResponseDto update(Long id, VehiculeRequestDto dto);

    void delete(Long id);
}
