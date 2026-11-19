package com.covoiturage.service.impl;

import com.covoiturage.dto.conducteur.ConducteurRequestDto;
import com.covoiturage.dto.conducteur.ConducteurResponseDto;
import com.covoiturage.entity.Conducteur;
import com.covoiturage.exception.BusinessRuleException;
import com.covoiturage.exception.ResourceNotFoundException;
import com.covoiturage.mapper.ConducteurMapper;
import com.covoiturage.repository.ConducteurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitaires - ConducteurService")
class ConducteurServiceImplTest {

    @Mock
    private ConducteurRepository conducteurRepository;

    @Mock
    private ConducteurMapper conducteurMapper;

    @InjectMocks
    private ConducteurServiceImpl conducteurService;

    private ConducteurRequestDto validRequestDto;
    private Conducteur conducteurEntity;
    private ConducteurResponseDto responseDto;

    @BeforeEach
    void setUp() {
        validRequestDto = new ConducteurRequestDto(
                "Hamid",
                "Alami",
                "hamid@example.com",
                "0612345678",
                "PERMIS-12345"
        );

        conducteurEntity = new Conducteur(
                "Hamid",
                "Alami",
                "hamid@example.com",
                "0612345678",
                "PERMIS-12345"
        );
        conducteurEntity.setId(1L);

        responseDto = new ConducteurResponseDto(
                1L,
                "Hamid",
                "Alami",
                "hamid@example.com",
                "0612345678",
                "PERMIS-12345"
        );
    }

    @Test
    @DisplayName("Création d'un conducteur avec succès (cas nominal)")
    void create_Success() {
        when(conducteurRepository.existsByEmail(validRequestDto.email())).thenReturn(false);
        when(conducteurRepository.existsByNumeroPermis(validRequestDto.numeroPermis())).thenReturn(false);
        when(conducteurMapper.toEntity(validRequestDto)).thenReturn(conducteurEntity);
        when(conducteurRepository.save(conducteurEntity)).thenReturn(conducteurEntity);
        when(conducteurMapper.toDto(conducteurEntity)).thenReturn(responseDto);

        ConducteurResponseDto result = conducteurService.create(validRequestDto);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo("hamid@example.com");
        verify(conducteurRepository, times(1)).save(conducteurEntity);
    }

    @Test
    @DisplayName("Refus de création si l'email existe déjà (règle refusée)")
    void create_DuplicateEmail_ThrowsBusinessRuleException() {
        when(conducteurRepository.existsByEmail(validRequestDto.email())).thenReturn(true);

        assertThatThrownBy(() -> conducteurService.create(validRequestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("existe déjà");

        verify(conducteurRepository, never()).save(any());
    }

    @Test
    @DisplayName("Refus de création si le permis existe déjà (règle refusée)")
    void create_DuplicateNumeroPermis_ThrowsBusinessRuleException() {
        when(conducteurRepository.existsByEmail(validRequestDto.email())).thenReturn(false);
        when(conducteurRepository.existsByNumeroPermis(validRequestDto.numeroPermis())).thenReturn(true);

        assertThatThrownBy(() -> conducteurService.create(validRequestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("numéro de permis");

        verify(conducteurRepository, never()).save(any());
    }

    @Test
    @DisplayName("Consultation d'un conducteur par ID existant")
    void getById_Success() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(conducteurEntity));
        when(conducteurMapper.toDto(conducteurEntity)).thenReturn(responseDto);

        ConducteurResponseDto result = conducteurService.getById(1L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Consultation d'un conducteur inexistant lève ResourceNotFoundException (404)")
    void getById_NotFound_ThrowsResourceNotFoundException() {
        when(conducteurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conducteurService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("introuvable");
    }

    @Test
    @DisplayName("Recherche de conducteurs par mot-clé")
    void search_ReturnsMatchingList() {
        when(conducteurRepository.search("hamid")).thenReturn(List.of(conducteurEntity));
        when(conducteurMapper.toDto(conducteurEntity)).thenReturn(responseDto);

        List<ConducteurResponseDto> results = conducteurService.search("hamid");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).nom()).isEqualTo("Hamid");
    }
}
