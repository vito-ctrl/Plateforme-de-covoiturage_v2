package com.covoiturage.service.impl;

import com.covoiturage.dto.passager.PassagerRequestDto;
import com.covoiturage.dto.passager.PassagerResponseDto;
import com.covoiturage.entity.Passager;
import com.covoiturage.exception.BusinessRuleException;
import com.covoiturage.exception.ResourceNotFoundException;
import com.covoiturage.mapper.PassagerMapper;
import com.covoiturage.repository.PassagerRepository;
import com.covoiturage.service.PassagerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PassagerServiceImpl implements PassagerService {

    private static final Logger log = LoggerFactory.getLogger(PassagerServiceImpl.class);

    private final PassagerRepository passagerRepository;
    private final PassagerMapper passagerMapper;

    public PassagerServiceImpl(PassagerRepository passagerRepository, PassagerMapper passagerMapper) {
        this.passagerRepository = passagerRepository;
        this.passagerMapper = passagerMapper;
    }

    @Override
    public PassagerResponseDto create(PassagerRequestDto dto) {
        log.info("Création d'un nouveau passager avec l'email : {}", dto.email());

        if (passagerRepository.existsByEmail(dto.email())) {
            log.warn("Refus de création : l'email {} est déjà utilisé par un autre passager", dto.email());
            throw new BusinessRuleException("Un passager avec cet email existe déjà : " + dto.email());
        }

        Passager passager = passagerMapper.toEntity(dto);
        Passager saved = passagerRepository.save(passager);

        log.info("Passager créé avec succès avec l'id : {}", saved.getId());
        return passagerMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PassagerResponseDto getById(Long id) {
        Passager passager = findPassagerById(id);
        return passagerMapper.toDto(passager);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PassagerResponseDto> getAll(Pageable pageable) {
        return passagerRepository.findAll(pageable)
                .map(passagerMapper::toDto);
    }

    @Override
    public PassagerResponseDto update(Long id, PassagerRequestDto dto) {
        log.info("Mise à jour du passager avec l'id : {}", id);
        Passager passager = findPassagerById(id);

        if (passagerRepository.existsByEmailAndIdNot(dto.email(), id)) {
            log.warn("Refus de mise à jour : l'email {} est déjà utilisé par un autre passager", dto.email());
            throw new BusinessRuleException("Un autre passager avec cet email existe déjà : " + dto.email());
        }

        passagerMapper.updateEntityFromDto(dto, passager);
        Passager updated = passagerRepository.save(passager);

        log.info("Passager avec l'id {} mis à jour avec succès", id);
        return passagerMapper.toDto(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public PassagerResponseDto getByEmail(String email) {
        log.info("Recherche du passager avec l'email : {}", email);
        Passager passager = passagerRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("Passager introuvable avec l'email : {}", email);
                    return new ResourceNotFoundException("Passager introuvable avec l'email : " + email);
                });
        return passagerMapper.toDto(passager);
    }

    @Override
    public void delete(Long id) {
        log.info("Suppression du passager avec l'id : {}", id);
        Passager passager = findPassagerById(id);
        passagerRepository.delete(passager);
        log.info("Passager avec l'id {} supprimé avec succès", id);
    }

    private Passager findPassagerById(Long id) {
        return passagerRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Passager avec l'id {} introuvable", id);
                    return new ResourceNotFoundException("Passager introuvable avec l'identifiant : " + id);
                });
    }
}
