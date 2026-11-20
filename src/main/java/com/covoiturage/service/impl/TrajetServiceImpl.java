package com.covoiturage.service.impl;

import com.covoiturage.dto.pointarret.PointArretRequestDto;
import com.covoiturage.dto.reservation.ReservationResponseDto;
import com.covoiturage.dto.trajet.TrajetRequestDto;
import com.covoiturage.dto.trajet.TrajetResponseDto;
import com.covoiturage.dto.trajet.TrajetSearchResponseDto;
import com.covoiturage.entity.Conducteur;
import com.covoiturage.entity.PointArret;
import com.covoiturage.entity.Reservation;
import com.covoiturage.entity.Trajet;
import com.covoiturage.entity.Vehicule;
import com.covoiturage.enums.StatutReservation;
import com.covoiturage.enums.StatutTrajet;
import com.covoiturage.exception.BadRequestException;
import com.covoiturage.exception.BusinessRuleException;
import com.covoiturage.exception.ForbiddenOperationException;
import com.covoiturage.exception.ResourceNotFoundException;
import com.covoiturage.mapper.ConducteurMapper;
import com.covoiturage.mapper.PointArretMapper;
import com.covoiturage.mapper.ReservationMapper;
import com.covoiturage.mapper.TrajetMapper;
import com.covoiturage.mapper.VehiculeMapper;
import com.covoiturage.repository.ConducteurRepository;
import com.covoiturage.repository.ReservationRepository;
import com.covoiturage.repository.TrajetRepository;
import com.covoiturage.repository.VehiculeRepository;
import com.covoiturage.service.TrajetService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class TrajetServiceImpl implements TrajetService {

    private static final Logger log = LoggerFactory.getLogger(TrajetServiceImpl.class);

    private final TrajetRepository trajetRepository;
    private final ConducteurRepository conducteurRepository;
    private final VehiculeRepository vehiculeRepository;
    private final ReservationRepository reservationRepository;
    private final TrajetMapper trajetMapper;
    private final PointArretMapper pointArretMapper;
    private final ConducteurMapper conducteurMapper;
    private final VehiculeMapper vehiculeMapper;
    private final ReservationMapper reservationMapper;

    public TrajetServiceImpl(TrajetRepository trajetRepository,
                             ConducteurRepository conducteurRepository,
                             VehiculeRepository vehiculeRepository,
                             ReservationRepository reservationRepository,
                             TrajetMapper trajetMapper,
                             PointArretMapper pointArretMapper,
                             ConducteurMapper conducteurMapper,
                             VehiculeMapper vehiculeMapper,
                             ReservationMapper reservationMapper) {
        this.trajetRepository = trajetRepository;
        this.conducteurRepository = conducteurRepository;
        this.vehiculeRepository = vehiculeRepository;
        this.reservationRepository = reservationRepository;
        this.trajetMapper = trajetMapper;
        this.pointArretMapper = pointArretMapper;
        this.conducteurMapper = conducteurMapper;
        this.vehiculeMapper = vehiculeMapper;
        this.reservationMapper = reservationMapper;
    }

    @Override
    public TrajetResponseDto create(TrajetRequestDto dto) {
        log.info("Publication d'un nouveau trajet par le conducteur id : {}", dto.conducteurId());

        Conducteur conducteur = conducteurRepository.findById(dto.conducteurId())
                .orElseThrow(() -> {
                    log.warn("Conducteur introuvable avec l'id : {}", dto.conducteurId());
                    return new ResourceNotFoundException("Conducteur introuvable avec l'identifiant : " + dto.conducteurId());
                });

        Vehicule vehicule = vehiculeRepository.findById(dto.vehiculeId())
                .orElseThrow(() -> {
                    log.warn("Véhicule introuvable avec l'id : {}", dto.vehiculeId());
                    return new ResourceNotFoundException("Véhicule introuvable avec l'identifiant : " + dto.vehiculeId());
                });

        if (!vehicule.getConducteur().getId().equals(conducteur.getId())) {
            log.warn("Refus de publication : le véhicule {} n'appartient pas au conducteur {}", dto.vehiculeId(), dto.conducteurId());
            throw new ForbiddenOperationException("Le conducteur ne peut publier qu'avec l'un de ses propres véhicules");
        }

        if (dto.placesProposees() < 1 || dto.placesProposees() > vehicule.getCapacite()) {
            log.warn("Refus de publication : nombre de places proposé {} invalide pour une capacité de {}",
                    dto.placesProposees(), vehicule.getCapacite());
            throw new BadRequestException("Le nombre de places proposées doit être compris entre 1 et la capacité du véhicule ("
                    + vehicule.getCapacite() + " places au maximum)");
        }

        if (dto.pointsArret() == null || dto.pointsArret().size() < 2) {
            log.warn("Refus de publication : moins de 2 points d'arrêt fournis");
            throw new BadRequestException("Un trajet doit comporter au moins 2 points d'arrêt (départ et arrivée)");
        }

        List<PointArretRequestDto> sortedPoints = dto.pointsArret().stream()
                .sorted(Comparator.comparing(PointArretRequestDto::ordre))
                .toList();

        PointArretRequestDto premierPoint = sortedPoints.get(0);
        if (premierPoint.ordre() != 0) {
            log.warn("Refus de publication : le premier point d'arrêt n'a pas l'ordre 0");
            throw new BadRequestException("Le premier point d'arrêt doit avoir l'ordre 0 (départ)");
        }

        if (premierPoint.prixDepuisDepart().compareTo(BigDecimal.ZERO) != 0) {
            log.warn("Refus de publication : le prix du point de départ est de {} au lieu de 0", premierPoint.prixDepuisDepart());
            throw new BadRequestException("Le prix depuis le départ au premier point doit être égal à 0 DH");
        }

        if (!premierPoint.heurePassage().isAfter(LocalDateTime.now())) {
            log.warn("Refus de publication : l'heure de départ {} n'est pas dans le futur", premierPoint.heurePassage());
            throw new BadRequestException("La date et heure de départ doivent être dans le futur");
        }

        Set<String> villesUniques = new HashSet<>();
        for (PointArretRequestDto p : sortedPoints) {
            String villeNormalisee = p.ville().trim().toLowerCase();
            if (!villesUniques.add(villeNormalisee)) {
                log.warn("Refus de publication : la ville {} est présente en double", p.ville());
                throw new BadRequestException("Une ville ne peut apparaître qu'une seule fois sur le parcours : " + p.ville());
            }
        }

        for (int i = 1; i < sortedPoints.size(); i++) {
            PointArretRequestDto precedent = sortedPoints.get(i - 1);
            PointArretRequestDto courant = sortedPoints.get(i);

            if (!courant.heurePassage().isAfter(precedent.heurePassage())) {
                log.warn("Refus de publication : heure de passage non croissante entre {} et {}", precedent.ville(), courant.ville());
                throw new BadRequestException("Les heures de passage doivent être strictement croissantes");
            }

            if (courant.prixDepuisDepart().compareTo(precedent.prixDepuisDepart()) <= 0) {
                log.warn("Refus de publication : prix non croissant entre {} et {}", precedent.ville(), courant.ville());
                throw new BadRequestException("Les prix depuis le départ doivent être strictement croissants");
            }
        }

        PointArretRequestDto dernierPoint = sortedPoints.get(sortedPoints.size() - 1);

        Trajet trajet = new Trajet();
        trajet.setConducteur(conducteur);
        trajet.setVehicule(vehicule);
        trajet.setVilleDepart(premierPoint.ville().trim());
        trajet.setVilleArrivee(dernierPoint.ville().trim());
        trajet.setDateDepart(premierPoint.heurePassage());
        trajet.setPlacesProposees(dto.placesProposees());
        trajet.setStatut(StatutTrajet.PUBLIE);

        for (PointArretRequestDto pDto : sortedPoints) {
            PointArret point = pointArretMapper.toEntity(pDto);
            point.setVille(pDto.ville().trim());
            point.setPrixDepuisDepart(pDto.prixDepuisDepart().setScale(2, RoundingMode.HALF_UP));
            trajet.addPointArret(point);
        }

        Trajet saved = trajetRepository.save(trajet);
        log.info("Trajet publié avec succès avec l'id : {} ({} -> {})", saved.getId(), saved.getVilleDepart(), saved.getVilleArrivee());

        return trajetMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TrajetResponseDto getById(Long id) {
        log.info("Consultation du trajet avec l'id : {}", id);
        Trajet trajet = trajetRepository.findByIdWithDetails(id)
                .orElseThrow(() -> {
                    log.warn("Trajet avec l'id {} introuvable", id);
                    return new ResourceNotFoundException("Trajet introuvable avec l'identifiant : " + id);
                });
        return trajetMapper.toDto(trajet);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TrajetSearchResponseDto> search(String villeDepart, String villeArrivee, LocalDate date,
                                                BigDecimal prixMax, Pageable pageable) {
        log.info("Recherche de trajets de {} vers {} pour la date {}", villeDepart, villeArrivee, date);

        if (villeDepart == null || villeDepart.isBlank() || villeArrivee == null || villeArrivee.isBlank()) {
            log.warn("Critères de recherche incomplets : villeDepart ou villeArrivee manquante");
            throw new BadRequestException("Les villes de départ et d'arrivée sont obligatoires pour la recherche");
        }

        if (date == null) {
            log.warn("Critères de recherche incomplets : date de départ manquante");
            throw new BadRequestException("La date de départ est obligatoire pour la recherche");
        }

        LocalDateTime dateDebut = date.atStartOfDay();
        LocalDateTime dateFin = date.atTime(LocalTime.MAX);

        Page<Object[]> results = trajetRepository.searchTrajets(
                villeDepart.trim(),
                villeArrivee.trim(),
                dateDebut,
                dateFin,
                prixMax,
                pageable
        );

        List<TrajetSearchResponseDto> content = results.getContent().stream().map(row -> {
            Trajet t = (Trajet) row[0];
            PointArret pDepart = (PointArret) row[1];
            PointArret pArrivee = (PointArret) row[2];
            BigDecimal prixSegment = (BigDecimal) row[3];
            Long placesRestantes = (Long) row[4];

            return new TrajetSearchResponseDto(
                    t.getId(),
                    conducteurMapper.toDto(t.getConducteur()),
                    vehiculeMapper.toDto(t.getVehicule()),
                    pDepart.getVille(),
                    pArrivee.getVille(),
                    pDepart.getHeurePassage(),
                    pArrivee.getHeurePassage(),
                    prixSegment.setScale(2, RoundingMode.HALF_UP),
                    placesRestantes != null ? placesRestantes.intValue() : t.getPlacesRestantes(),
                    t.getStatut(),
                    t.getPointsArret().stream().map(pointArretMapper::toDto).toList()
            );
        }).toList();

        return new PageImpl<>(content, pageable, results.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponseDto> getReservations(Long trajetId, Long conducteurId) {
        log.info("Consultation des réservations pour le trajet id : {} par le conducteur id : {}", trajetId, conducteurId);

        Trajet trajet = findTrajetById(trajetId);
        if (!trajet.getConducteur().getId().equals(conducteurId)) {
            log.warn("Accès refusé : le conducteur {} n'est pas le propriétaire du trajet {}", conducteurId, trajetId);
            throw new ForbiddenOperationException("Vous n'êtes pas autorisé à consulter les réservations d'un trajet qui ne vous appartient pas");
        }

        return reservationRepository.findByTrajetIdWithDetails(trajetId).stream()
                .map(reservationMapper::toDto)
                .toList();
    }

    @Override
    public TrajetResponseDto terminerTrajet(Long trajetId, Long conducteurId) {
        log.info("Demande de clôture du trajet id : {} par le conducteur id : {}", trajetId, conducteurId);

        Trajet trajet = findTrajetById(trajetId);
        if (!trajet.getConducteur().getId().equals(conducteurId)) {
            log.warn("Refus de clôture : le conducteur {} n'est pas le propriétaire du trajet {}", conducteurId, trajetId);
            throw new ForbiddenOperationException("Seul le conducteur propriétaire peut terminer ce trajet");
        }

        if (trajet.getStatut() == StatutTrajet.TERMINE || trajet.getStatut() == StatutTrajet.ANNULE) {
            log.warn("Refus de clôture : le trajet {} est déjà {}", trajetId, trajet.getStatut());
            throw new BusinessRuleException("Impossible de terminer un trajet avec le statut " + trajet.getStatut());
        }

        if (!LocalDateTime.now().isAfter(trajet.getDateDepart())) {
            log.warn("Refus de clôture : l'heure de départ {} n'est pas encore passée", trajet.getDateDepart());
            throw new BusinessRuleException("Un trajet ne peut être terminé qu'après son heure de départ");
        }

        trajet.setStatut(StatutTrajet.TERMINE);
        Trajet saved = trajetRepository.save(trajet);
        log.info("Trajet {} terminé avec succès", trajetId);

        return trajetMapper.toDto(saved);
    }

    @Override
    public void annulerTrajet(Long trajetId, Long conducteurId) {
        log.info("Demande d'annulation du trajet id : {} par le conducteur id : {}", trajetId, conducteurId);

        Trajet trajet = findTrajetById(trajetId);
        if (!trajet.getConducteur().getId().equals(conducteurId)) {
            log.warn("Refus d'annulation : le conducteur {} n'est pas le propriétaire du trajet {}", conducteurId, trajetId);
            throw new ForbiddenOperationException("Seul le conducteur propriétaire peut annuler ce trajet");
        }

        if (trajet.getStatut() == StatutTrajet.TERMINE || trajet.getStatut() == StatutTrajet.ANNULE) {
            log.warn("Refus d'annulation : le trajet {} est déjà {}", trajetId, trajet.getStatut());
            throw new BusinessRuleException("Impossible d'annuler un trajet déjà " + (trajet.getStatut() == StatutTrajet.TERMINE ? "terminé" : "annulé"));
        }

        trajet.setStatut(StatutTrajet.ANNULE);
        trajetRepository.save(trajet);

        List<Reservation> reservations = reservationRepository.findByTrajetIdAndStatut(trajetId, StatutReservation.CONFIRMEE);
        for (Reservation res : reservations) {
            res.setStatut(StatutReservation.ANNULEE);
        }
        reservationRepository.saveAll(reservations);

        log.info("Trajet {} et ses {} réservation(s) confirmée(s) annulés avec succès", trajetId, reservations.size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrajetResponseDto> getByConducteurId(Long conducteurId) {
        log.info("Consultation des trajets pour le conducteur id : {}", conducteurId);
        if (!conducteurRepository.existsById(conducteurId)) {
            log.warn("Conducteur id {} introuvable", conducteurId);
            throw new ResourceNotFoundException("Conducteur introuvable avec l'identifiant : " + conducteurId);
        }

        return trajetRepository.findByConducteurId(conducteurId).stream()
                .map(trajetMapper::toDto)
                .toList();
    }

    private Trajet findTrajetById(Long id) {
        return trajetRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Trajet avec l'id {} introuvable", id);
                    return new ResourceNotFoundException("Trajet introuvable avec l'identifiant : " + id);
                });
    }
}
