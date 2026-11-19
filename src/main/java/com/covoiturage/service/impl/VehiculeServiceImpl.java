package com.covoiturage.service.impl;

import com.covoiturage.dto.vehicule.VehiculeRequestDto;
import com.covoiturage.dto.vehicule.VehiculeResponseDto;
import com.covoiturage.entity.Conducteur;
import com.covoiturage.entity.Vehicule;
import com.covoiturage.exception.BadRequestException;
import com.covoiturage.exception.BusinessRuleException;
import com.covoiturage.exception.ForbiddenOperationException;
import com.covoiturage.exception.ResourceNotFoundException;
import com.covoiturage.mapper.VehiculeMapper;
import com.covoiturage.repository.ConducteurRepository;
import com.covoiturage.repository.VehiculeRepository;
import com.covoiturage.service.VehiculeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class VehiculeServiceImpl implements VehiculeService {

    private static final Logger log = LoggerFactory.getLogger(VehiculeServiceImpl.class);

    private final VehiculeRepository vehiculeRepository;
    private final ConducteurRepository conducteurRepository;
    private final VehiculeMapper vehiculeMapper;

    public VehiculeServiceImpl(VehiculeRepository vehiculeRepository,
                               ConducteurRepository conducteurRepository,
                               VehiculeMapper vehiculeMapper) {
        this.vehiculeRepository = vehiculeRepository;
        this.conducteurRepository = conducteurRepository;
        this.vehiculeMapper = vehiculeMapper;
    }

    @Override
    public VehiculeResponseDto create(VehiculeRequestDto dto) {
        log.info("Création d'un nouveau véhicule avec l'immatriculation : {}", dto.immatriculation());

        validateCapacite(dto.capacite());

        if (vehiculeRepository.existsByImmatriculation(dto.immatriculation())) {
            log.warn("Refus de création : l'immatriculation {} est déjà enregistrée", dto.immatriculation());
            throw new BusinessRuleException("Un véhicule avec cette immatriculation existe déjà : " + dto.immatriculation());
        }

        Conducteur conducteur = conducteurRepository.findById(dto.conducteurId())
                .orElseThrow(() -> {
                    log.warn("Conducteur propriétaire avec l'id {} introuvable", dto.conducteurId());
                    return new ResourceNotFoundException("Conducteur introuvable avec l'identifiant : " + dto.conducteurId());
                });

        Vehicule vehicule = vehiculeMapper.toEntity(dto);
        vehicule.setConducteur(conducteur);

        Vehicule saved = vehiculeRepository.save(vehicule);
        log.info("Véhicule créé avec succès avec l'id : {}", saved.getId());

        return vehiculeMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public VehiculeResponseDto getById(Long id) {
        Vehicule vehicule = findVehiculeById(id);
        return vehiculeMapper.toDto(vehicule);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VehiculeResponseDto> getByConducteurId(Long conducteurId) {
        log.info("Consultation des véhicules pour le conducteur : {}", conducteurId);
        if (!conducteurRepository.existsById(conducteurId)) {
            log.warn("Conducteur avec l'id {} introuvable", conducteurId);
            throw new ResourceNotFoundException("Conducteur introuvable avec l'identifiant : " + conducteurId);
        }

        return vehiculeRepository.findByConducteurId(conducteurId)
                .stream()
                .map(vehiculeMapper::toDto)
                .toList();
    }

    @Override
    public VehiculeResponseDto update(Long id, VehiculeRequestDto dto) {
        log.info("Mise à jour du véhicule avec l'id : {}", id);
        Vehicule vehicule = findVehiculeById(id);

        validateCapacite(dto.capacite());

        if (vehiculeRepository.existsByImmatriculationAndIdNot(dto.immatriculation(), id)) {
            log.warn("Refus de mise à jour : l'immatriculation {} est déjà utilisée par un autre véhicule", dto.immatriculation());
            throw new BusinessRuleException("Un autre véhicule avec cette immatriculation existe déjà : " + dto.immatriculation());
        }

        // Un véhicule appartient à un seul conducteur : si le conducteurId change, vérifier l'autorisation
        if (!vehicule.getConducteur().getId().equals(dto.conducteurId())) {
            log.warn("Tentative de transfert illégal du véhicule {} vers un autre conducteur {}", id, dto.conducteurId());
            throw new ForbiddenOperationException("Un véhicule ne peut pas être transféré à un autre conducteur");
        }

        vehiculeMapper.updateEntityFromDto(dto, vehicule);
        Vehicule updated = vehiculeRepository.save(vehicule);

        log.info("Véhicule avec l'id {} mis à jour avec succès", id);
        return vehiculeMapper.toDto(updated);
    }

    @Override
    public void delete(Long id) {
        log.info("Tentative de suppression du véhicule avec l'id : {}", id);
        Vehicule vehicule = findVehiculeById(id);

        // Règle métier : supprimer un véhicule lorsqu'il n'est associé à aucun trajet
        if (vehicule.getTrajets() != null && !vehicule.getTrajets().isEmpty()) {
            log.warn("Refus de suppression : le véhicule {} est associé à {} trajet(s)", id, vehicule.getTrajets().size());
            throw new BusinessRuleException("Impossible de supprimer ce véhicule : il est associé à un ou plusieurs trajets");
        }

        vehiculeRepository.delete(vehicule);
        log.info("Véhicule avec l'id {} supprimé avec succès", id);
    }

    private Vehicule findVehiculeById(Long id) {
        return vehiculeRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Véhicule avec l'id {} introuvable", id);
                    return new ResourceNotFoundException("Véhicule introuvable avec l'identifiant : " + id);
                });
    }

    private void validateCapacite(Integer capacite) {
        if (capacite == null || capacite < 1 || capacite > 8) {
            log.warn("Capacité invalide refusée : {}", capacite);
            throw new BadRequestException("La capacité du véhicule doit être comprise entre 1 et 8 places passagers");
        }
    }
}
