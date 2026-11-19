package com.covoiturage.service.impl;

import com.covoiturage.dto.conducteur.ConducteurRequestDto;
import com.covoiturage.dto.conducteur.ConducteurResponseDto;
import com.covoiturage.entity.Conducteur;
import com.covoiturage.exception.BusinessRuleException;
import com.covoiturage.exception.ResourceNotFoundException;
import com.covoiturage.mapper.ConducteurMapper;
import com.covoiturage.repository.ConducteurRepository;
import com.covoiturage.service.ConducteurService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ConducteurServiceImpl implements ConducteurService {

    private static final Logger log = LoggerFactory.getLogger(ConducteurServiceImpl.class);

    private final ConducteurRepository conducteurRepository;
    private final ConducteurMapper conducteurMapper;

    public ConducteurServiceImpl(ConducteurRepository conducteurRepository, ConducteurMapper conducteurMapper) {
        this.conducteurRepository = conducteurRepository;
        this.conducteurMapper = conducteurMapper;
    }

    @Override
    public ConducteurResponseDto create(ConducteurRequestDto dto) {
        log.info("Création d'un nouveau conducteur avec l'email : {}", dto.email());

        if (conducteurRepository.existsByEmail(dto.email())) {
            log.warn("Refus de création : l'email {} est déjà utilisé", dto.email());
            throw new BusinessRuleException("Un conducteur avec cet email existe déjà : " + dto.email());
        }

        if (conducteurRepository.existsByNumeroPermis(dto.numeroPermis())) {
            log.warn("Refus de création : le numéro de permis {} est déjà utilisé", dto.numeroPermis());
            throw new BusinessRuleException("Un conducteur avec ce numéro de permis existe déjà : " + dto.numeroPermis());
        }

        Conducteur conducteur = conducteurMapper.toEntity(dto);
        Conducteur saved = conducteurRepository.save(conducteur);

        log.info("Conducteur créé avec succès avec l'id : {}", saved.getId());
        return conducteurMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ConducteurResponseDto getById(Long id) {
        Conducteur conducteur = findConducteurById(id);
        return conducteurMapper.toDto(conducteur);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConducteurResponseDto> getAll(Pageable pageable) {
        return conducteurRepository.findAll(pageable)
                .map(conducteurMapper::toDto);
    }

    @Override
    public ConducteurResponseDto update(Long id, ConducteurRequestDto dto) {
        log.info("Mise à jour du conducteur avec l'id : {}", id);
        Conducteur conducteur = findConducteurById(id);

        if (conducteurRepository.existsByEmailAndIdNot(dto.email(), id)) {
            log.warn("Refus de mise à jour : l'email {} est déjà utilisé par un autre conducteur", dto.email());
            throw new BusinessRuleException("Un autre conducteur avec cet email existe déjà : " + dto.email());
        }

        if (conducteurRepository.existsByNumeroPermisAndIdNot(dto.numeroPermis(), id)) {
            log.warn("Refus de mise à jour : le permis {} est déjà utilisé par un autre conducteur", dto.numeroPermis());
            throw new BusinessRuleException("Un autre conducteur avec ce numéro de permis existe déjà : " + dto.numeroPermis());
        }

        conducteurMapper.updateEntityFromDto(dto, conducteur);
        Conducteur updated = conducteurRepository.save(conducteur);

        log.info("Conducteur avec l'id {} mis à jour avec succès", id);
        return conducteurMapper.toDto(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConducteurResponseDto> search(String query) {
        log.info("Recherche de conducteurs avec le mot-clé : {}", query);
        return conducteurRepository.search(query)
                .stream()
                .map(conducteurMapper::toDto)
                .toList();
    }

    @Override
    public void delete(Long id) {
        log.info("Suppression du conducteur avec l'id : {}", id);
        Conducteur conducteur = findConducteurById(id);
        conducteurRepository.delete(conducteur);
        log.info("Conducteur avec l'id {} supprimé avec succès", id);
    }

    private Conducteur findConducteurById(Long id) {
        return conducteurRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Conducteur avec l'id {} introuvable", id);
                    return new ResourceNotFoundException("Conducteur introuvable avec l'identifiant : " + id);
                });
    }
}
