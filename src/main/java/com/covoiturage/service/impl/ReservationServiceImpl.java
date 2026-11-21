package com.covoiturage.service.impl;

import com.covoiturage.dto.reservation.ReservationRequestDto;
import com.covoiturage.dto.reservation.ReservationResponseDto;
import com.covoiturage.entity.Passager;
import com.covoiturage.entity.PointArret;
import com.covoiturage.entity.Reservation;
import com.covoiturage.entity.Trajet;
import com.covoiturage.enums.StatutReservation;
import com.covoiturage.enums.StatutTrajet;
import com.covoiturage.exception.BadRequestException;
import com.covoiturage.exception.BusinessRuleException;
import com.covoiturage.exception.ForbiddenOperationException;
import com.covoiturage.exception.ResourceNotFoundException;
import com.covoiturage.mapper.ReservationMapper;
import com.covoiturage.repository.PassagerRepository;
import com.covoiturage.repository.ReservationRepository;
import com.covoiturage.repository.TrajetRepository;
import com.covoiturage.service.ReservationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class ReservationServiceImpl implements ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationServiceImpl.class);

    private final ReservationRepository reservationRepository;
    private final TrajetRepository trajetRepository;
    private final PassagerRepository passagerRepository;
    private final ReservationMapper reservationMapper;

    public ReservationServiceImpl(ReservationRepository reservationRepository,
                                  TrajetRepository trajetRepository,
                                  PassagerRepository passagerRepository,
                                  ReservationMapper reservationMapper) {
        this.reservationRepository = reservationRepository;
        this.trajetRepository = trajetRepository;
        this.passagerRepository = passagerRepository;
        this.reservationMapper = reservationMapper;
    }

    @Override
    public ReservationResponseDto create(ReservationRequestDto dto) {
        log.info("Création d'une réservation : passager {} sur le trajet {}", dto.passagerId(), dto.trajetId());

        Passager passager = passagerRepository.findById(dto.passagerId())
                .orElseThrow(() -> {
                    log.warn("Passager introuvable avec l'id : {}", dto.passagerId());
                    return new ResourceNotFoundException("Passager introuvable avec l'identifiant : " + dto.passagerId());
                });

        Trajet trajet = trajetRepository.findByIdWithDetails(dto.trajetId())
                .orElseThrow(() -> {
                    log.warn("Trajet introuvable avec l'id : {}", dto.trajetId());
                    return new ResourceNotFoundException("Trajet introuvable avec l'identifiant : " + dto.trajetId());
                });

        if (trajet.getStatut() != StatutTrajet.PUBLIE) {
            log.warn("Refus de réservation : le trajet {} a le statut {}", dto.trajetId(), trajet.getStatut());
            throw new BusinessRuleException("Impossible de réserver : le trajet n'est pas ouvert à la réservation (statut : "
                    + trajet.getStatut() + ")");
        }

        if (reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(dto.passagerId(), dto.trajetId(), StatutReservation.CONFIRMEE)) {
            log.warn("Refus de réservation : le passager {} a déjà une réservation confirmée sur le trajet {}",
                    dto.passagerId(), dto.trajetId());
            throw new BusinessRuleException("Un passager ne peut avoir qu'une seule réservation confirmée par trajet");
        }

        PointArret pointMontee = trajet.getPointsArret().stream()
                .filter(p -> p.getId().equals(dto.pointMonteeId()))
                .findFirst()
                .orElseThrow(() -> {
                    log.warn("Point de montée {} introuvable sur le trajet {}", dto.pointMonteeId(), dto.trajetId());
                    return new BadRequestException("Le point de montée n'appartient pas au trajet");
                });

        PointArret pointDescente = trajet.getPointsArret().stream()
                .filter(p -> p.getId().equals(dto.pointDescenteId()))
                .findFirst()
                .orElseThrow(() -> {
                    log.warn("Point de descente {} introuvable sur le trajet {}", dto.pointDescenteId(), dto.trajetId());
                    return new BadRequestException("Le point de descente n'appartient pas au trajet");
                });

        if (pointMontee.getOrdre() >= pointDescente.getOrdre()) {
            log.warn("Refus de réservation : montée à {} (ordre {}) après la descente à {} (ordre {})",
                    pointMontee.getVille(), pointMontee.getOrdre(), pointDescente.getVille(), pointDescente.getOrdre());
            throw new BadRequestException("Le point de montée (" + pointMontee.getVille()
                    + ") doit être situé avant le point de descente (" + pointDescente.getVille() + ")");
        }

        int placesRestantes = trajet.getPlacesRestantes();
        if (dto.nombrePlaces() > placesRestantes) {
            log.warn("Refus de réservation : {} place(s) demandée(s) mais seulement {} place(s) restante(s)",
                    dto.nombrePlaces(), placesRestantes);
            throw new BusinessRuleException("Nombre de places insuffisant (demandé : "
                    + dto.nombrePlaces() + ", restantes : " + placesRestantes + ")");
        }

        BigDecimal prixUnitaire = pointDescente.getPrixDepuisDepart().subtract(pointMontee.getPrixDepuisDepart());
        BigDecimal montantTotal = prixUnitaire.multiply(BigDecimal.valueOf(dto.nombrePlaces()))
                .setScale(2, RoundingMode.HALF_UP);

        Reservation reservation = new Reservation(
                passager,
                trajet,
                pointMontee,
                pointDescente,
                dto.nombrePlaces(),
                montantTotal
        );

        Reservation saved = reservationRepository.save(reservation);
        trajet.addReservation(saved);

        if (trajet.getPlacesRestantes() == 0) {
            trajet.setStatut(StatutTrajet.COMPLET);
            trajetRepository.save(trajet);
            log.info("Le trajet {} est désormais COMPLET", trajet.getId());
        }

        log.info("Réservation créée avec succès id : {} (Montant : {} DH, Places : {})",
                saved.getId(), saved.getMontantTotal(), saved.getNombrePlaces());

        return reservationMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationResponseDto getById(Long id) {
        log.info("Consultation de la réservation avec l'id : {}", id);
        Reservation reservation = reservationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> {
                    log.warn("Réservation avec l'id {} introuvable", id);
                    return new ResourceNotFoundException("Réservation introuvable avec l'identifiant : " + id);
                });
        return reservationMapper.toDto(reservation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponseDto> getByPassagerId(Long passagerId) {
        log.info("Consultation des réservations pour le passager avec l'id : {}", passagerId);
        if (!passagerRepository.existsById(passagerId)) {
            log.warn("Passager avec l'id {} introuvable", passagerId);
            throw new ResourceNotFoundException("Passager introuvable avec l'identifiant : " + passagerId);
        }

        return reservationRepository.findByPassagerIdWithDetails(passagerId).stream()
                .map(reservationMapper::toDto)
                .toList();
    }

    @Override
    public void annuler(Long reservationId, Long passagerId) {
        log.info("Demande d'annulation de la réservation id : {} par le passager id : {}", reservationId, passagerId);

        Reservation reservation = reservationRepository.findByIdWithDetails(reservationId)
                .orElseThrow(() -> {
                    log.warn("Réservation avec l'id {} introuvable", reservationId);
                    return new ResourceNotFoundException("Réservation introuvable avec l'identifiant : " + reservationId);
                });

        if (!reservation.getPassager().getId().equals(passagerId)) {
            log.warn("Accès refusé : le passager {} n'est pas le propriétaire de la réservation {}", passagerId, reservationId);
            throw new ForbiddenOperationException("Vous n'êtes pas autorisé à annuler une réservation qui ne vous appartient pas");
        }

        if (reservation.getStatut() != StatutReservation.CONFIRMEE) {
            log.warn("Refus d'annulation : la réservation {} a déjà le statut {}", reservationId, reservation.getStatut());
            throw new BusinessRuleException("Seule une réservation confirmée peut être annulée");
        }

        LocalDateTime dateDepart = reservation.getTrajet().getDateDepart();
        LocalDateTime deadline = dateDepart.minusHours(24);

        if (!LocalDateTime.now().isBefore(deadline)) {
            log.warn("Refus d'annulation : délai de 24h avant départ dépassé (départ prévu : {})", dateDepart);
            throw new BusinessRuleException("L'annulation est impossible : le délai de 24 heures avant le départ est dépassé");
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        reservationRepository.save(reservation);

        Trajet trajet = reservation.getTrajet();
        if (trajet.getStatut() == StatutTrajet.COMPLET) {
            trajet.setStatut(StatutTrajet.PUBLIE);
            trajetRepository.save(trajet);
            log.info("Une place s'est libérée suite à annulation : le trajet {} redevient PUBLIE", trajet.getId());
        }

        log.info("Réservation {} annulée avec succès", reservationId);
    }
}
