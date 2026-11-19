package com.covoiturage.service;

import com.covoiturage.dto.passager.PassagerRequestDto;
import com.covoiturage.dto.passager.PassagerResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PassagerService {

    PassagerResponseDto create(PassagerRequestDto dto);

    PassagerResponseDto getById(Long id);

    Page<PassagerResponseDto> getAll(Pageable pageable);

    PassagerResponseDto update(Long id, PassagerRequestDto dto);

    PassagerResponseDto getByEmail(String email);

    void delete(Long id);
}
