package com.covoiturage.service;

import com.covoiturage.dto.conducteur.ConducteurRequestDto;
import com.covoiturage.dto.conducteur.ConducteurResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ConducteurService {

    ConducteurResponseDto create(ConducteurRequestDto dto);

    ConducteurResponseDto getById(Long id);

    Page<ConducteurResponseDto> getAll(Pageable pageable);

    ConducteurResponseDto update(Long id, ConducteurRequestDto dto);

    List<ConducteurResponseDto> search(String query);

    void delete(Long id);
}
