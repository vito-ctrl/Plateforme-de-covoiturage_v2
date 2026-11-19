package com.covoiturage.service.impl;

import com.covoiturage.dto.vehicule.VehiculeRequestDto;
import com.covoiturage.dto.vehicule.VehiculeResponseDto;
import com.covoiturage.entity.Conducteur;
import com.covoiturage.entity.Trajet;
import com.covoiturage.entity.Vehicule;
import com.covoiturage.exception.BadRequestException;
import com.covoiturage.exception.BusinessRuleException;
import com.covoiturage.exception.ForbiddenOperationException;
import com.covoiturage.exception.ResourceNotFoundException;
import com.covoiturage.mapper.VehiculeMapper;
import com.covoiturage.repository.ConducteurRepository;
import com.covoiturage.repository.VehiculeRepository;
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
@DisplayName("Tests Unitaires - VehiculeService")
class VehiculeServiceImplTest {

    @Mock
    private VehiculeRepository vehiculeRepository;

    @Mock
    private ConducteurRepository conducteurRepository;

    @Mock
    private VehiculeMapper vehiculeMapper;

    @InjectMocks
    private VehiculeServiceImpl vehiculeService;

    private Conducteur conducteur;
    private Vehicule vehicule;
    private VehiculeRequestDto requestDto;
    private VehiculeResponseDto responseDto;

    @BeforeEach
    void setUp() {
        conducteur = new Conducteur("Hamid", "Alami", "hamid@example.com", "0612345678", "PERMIS-12345");
        conducteur.setId(1L);

        requestDto = new VehiculeRequestDto("Dacia", "Logan", "12345-A-1", "Gris", 4, 1L);

        vehicule = new Vehicule("Dacia", "Logan", "12345-A-1", "Gris", 4, conducteur);
        vehicule.setId(10L);

        responseDto = new VehiculeResponseDto(10L, "Dacia", "Logan", "12345-A-1", "Gris", 4, 1L, "Alami Hamid");
    }

    @Test
    @DisplayName("Création d'un véhicule avec succès (cas nominal)")
    void create_Success() {
        when(vehiculeRepository.existsByImmatriculation(requestDto.immatriculation())).thenReturn(false);
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(conducteur));
        when(vehiculeMapper.toEntity(requestDto)).thenReturn(vehicule);
        when(vehiculeRepository.save(vehicule)).thenReturn(vehicule);
        when(vehiculeMapper.toDto(vehicule)).thenReturn(responseDto);

        VehiculeResponseDto result = vehiculeService.create(requestDto);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.capacite()).isEqualTo(4);
        verify(vehiculeRepository, times(1)).save(vehicule);
    }

    @Test
    @DisplayName("Refus de création si l'immatriculation existe déjà")
    void create_DuplicateImmatriculation_ThrowsBusinessRuleException() {
        when(vehiculeRepository.existsByImmatriculation(requestDto.immatriculation())).thenReturn(true);

        assertThatThrownBy(() -> vehiculeService.create(requestDto))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("immatriculation");

        verify(vehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Refus si la capacité dépasse 8 places (Scénario 7 : validation capacité)")
    void create_CapaciteSuperieureA8_ThrowsBadRequestException() {
        VehiculeRequestDto invalidDto = new VehiculeRequestDto("Mercedes", "Sprinter", "99999-B-2", "Blanc", 9, 1L);

        assertThatThrownBy(() -> vehiculeService.create(invalidDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("comprise entre 1 et 8");

        verify(vehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Refus si la capacité est inférieure à 1 place")
    void create_CapaciteInferieureA1_ThrowsBadRequestException() {
        VehiculeRequestDto invalidDto = new VehiculeRequestDto("Smart", "Fortwo", "99999-B-3", "Noir", 0, 1L);

        assertThatThrownBy(() -> vehiculeService.create(invalidDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("comprise entre 1 et 8");

        verify(vehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Refus de modification si on tente d'assigner le véhicule à un autre conducteur (403)")
    void update_DifferentOwner_ThrowsForbiddenOperationException() {
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(vehicule));
        // DTO avec un conducteurId différent (2L au lieu de 1L)
        VehiculeRequestDto foreignOwnerDto = new VehiculeRequestDto("Dacia", "Logan", "12345-A-1", "Gris", 4, 2L);

        assertThatThrownBy(() -> vehiculeService.update(10L, foreignOwnerDto))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("ne peut pas être transféré");

        verify(vehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Refus de suppression d'un véhicule s'il est associé à un trajet")
    void delete_WithAssociatedTrajets_ThrowsBusinessRuleException() {
        // Associer un trajet au véhicule
        Trajet trajet = new Trajet();
        vehicule.getTrajets().add(trajet);

        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(vehicule));

        assertThatThrownBy(() -> vehiculeService.delete(10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("associé à un ou plusieurs trajets");

        verify(vehiculeRepository, never()).delete(any());
    }
}
