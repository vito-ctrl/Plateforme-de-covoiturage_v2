package com.covoiturage.service.impl;

import com.covoiturage.dto.reservation.ReservationRequestDto;
import com.covoiturage.dto.reservation.ReservationResponseDto;
import com.covoiturage.entity.Conducteur;
import com.covoiturage.entity.Passager;
import com.covoiturage.entity.PointArret;
import com.covoiturage.entity.Reservation;
import com.covoiturage.entity.Trajet;
import com.covoiturage.entity.Vehicule;
import com.covoiturage.enums.StatutReservation;
import com.covoiturage.enums.StatutTrajet;
import com.covoiturage.exception.BadRequestException;
import com.covoiturage.exception.BusinessRuleException;
import com.covoiturage.exception.ForbiddenOperationException;
import com.covoiturage.mapper.ReservationMapper;
import com.covoiturage.repository.PassagerRepository;
import com.covoiturage.repository.ReservationRepository;
import com.covoiturage.repository.TrajetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitaires - ReservationService")
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private TrajetRepository trajetRepository;

    @Mock
    private PassagerRepository passagerRepository;

    @Mock
    private ReservationMapper reservationMapper;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    private Passager salma;
    private Passager karim;
    private Passager imane;
    private Trajet trajetHamid;
    private PointArret pRabat;
    private PointArret pCasablanca;
    private PointArret pSettat;
    private PointArret pMarrakech;
    private LocalDateTime departureDate;

    @BeforeEach
    void setUp() {
        salma = new Passager("Benali", "Salma", "salma@example.com", "0612345678");
        salma.setId(10L);

        karim = new Passager("Idrissi", "Karim", "karim@example.com", "0622334455");
        karim.setId(20L);

        imane = new Passager("Tahiri", "Imane", "imane@example.com", "0633445566");
        imane.setId(30L);

        departureDate = LocalDateTime.now().plusDays(4);

        Conducteur hamid = new Conducteur("Alami", "Hamid", "hamid@example.com", "0611223344", "PERMIS-HAMID");
        hamid.setId(1L);

        Vehicule dacia = new Vehicule("Dacia", "Logan", "12345-A-1", "Gris", 4, hamid);
        dacia.setId(100L);

        trajetHamid = new Trajet(hamid, dacia, "Rabat", "Marrakech", departureDate, 3);
        trajetHamid.setId(1000L);

        pRabat = new PointArret(trajetHamid, "Rabat", 0, departureDate, BigDecimal.ZERO);
        pRabat.setId(101L);

        pCasablanca = new PointArret(trajetHamid, "Casablanca", 1, departureDate.plusHours(1).plusMinutes(15), new BigDecimal("40.00"));
        pCasablanca.setId(102L);

        pSettat = new PointArret(trajetHamid, "Settat", 2, departureDate.plusHours(2).plusMinutes(15), new BigDecimal("70.00"));
        pSettat.setId(103L);

        pMarrakech = new PointArret(trajetHamid, "Marrakech", 3, departureDate.plusHours(4).plusMinutes(30), new BigDecimal("120.00"));
        pMarrakech.setId(104L);

        trajetHamid.addPointArret(pRabat);
        trajetHamid.addPointArret(pCasablanca);
        trajetHamid.addPointArret(pSettat);
        trajetHamid.addPointArret(pMarrakech);
    }

    @Test
    @DisplayName("Scénario 1 : Salma réserve 1 place Settat -> Marrakech -> 201 ; montant 50 DH ; 2 places restantes")
    void create_Salma_1Place_SettatToMarrakech_Success() {
        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(1000L)).thenReturn(Optional.of(trajetHamid));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 1000L, StatutReservation.CONFIRMEE)).thenReturn(false);

        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            r.setId(501L);
            return r;
        });

        when(reservationMapper.toDto(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            return new ReservationResponseDto(
                    r.getId(), null, r.getTrajet().getId(), null, null,
                    r.getNombrePlaces(), r.getMontantTotal(), r.getDateReservation(), r.getStatut()
            );
        });

        ReservationRequestDto request = new ReservationRequestDto(10L, 1000L, 103L, 104L, 1);
        ReservationResponseDto result = reservationService.create(request);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(501L);
        assertThat(result.montantTotal()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(result.nombrePlaces()).isEqualTo(1);
        assertThat(trajetHamid.getPlacesRestantes()).isEqualTo(2);
        assertThat(trajetHamid.getStatut()).isEqualTo(StatutTrajet.PUBLIE);
    }

    @Test
    @DisplayName("Scénario 3 : Karim réserve 2 places Casablanca -> Marrakech -> 201 ; montant 160 DH ; trajet DEVIENT COMPLET")
    void create_Karim_2Places_CasablancaToMarrakech_TrajetDevientComplet() {
        // Préalable : Salma a déjà pris 1 place
        Reservation resSalma = new Reservation(salma, trajetHamid, pSettat, pMarrakech, 1, new BigDecimal("50.00"));
        trajetHamid.addReservation(resSalma);

        when(passagerRepository.findById(20L)).thenReturn(Optional.of(karim));
        when(trajetRepository.findByIdWithDetails(1000L)).thenReturn(Optional.of(trajetHamid));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(20L, 1000L, StatutReservation.CONFIRMEE)).thenReturn(false);

        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            r.setId(502L);
            return r;
        });

        when(reservationMapper.toDto(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            return new ReservationResponseDto(
                    r.getId(), null, r.getTrajet().getId(), null, null,
                    r.getNombrePlaces(), r.getMontantTotal(), r.getDateReservation(), r.getStatut()
            );
        });

        // Karim réserve 2 places : (120 - 40) * 2 = 160 DH
        ReservationRequestDto request = new ReservationRequestDto(20L, 1000L, 102L, 104L, 2);
        ReservationResponseDto result = reservationService.create(request);

        assertThat(result).isNotNull();
        assertThat(result.montantTotal()).isEqualByComparingTo(new BigDecimal("160.00"));
        assertThat(trajetHamid.getPlacesRestantes()).isEqualTo(0);
        assertThat(trajetHamid.getStatut()).isEqualTo(StatutTrajet.COMPLET);
        verify(trajetRepository, times(1)).save(trajetHamid);
    }

    @Test
    @DisplayName("Scénario 4 : Imane réserve 1 place sur un trajet déjà COMPLET -> 409")
    void create_Imane_TripFull_ThrowsBusinessRuleException() {
        trajetHamid.setStatut(StatutTrajet.COMPLET);

        when(passagerRepository.findById(30L)).thenReturn(Optional.of(imane));
        when(trajetRepository.findByIdWithDetails(1000L)).thenReturn(Optional.of(trajetHamid));

        ReservationRequestDto request = new ReservationRequestDto(30L, 1000L, 101L, 104L, 1);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("n'est pas ouvert à la réservation");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Scénario 6 : Imane réserve avec la montée à Marrakech et la descente à Settat -> 400 (montée après descente)")
    void create_PickupAfterDropoff_ThrowsBadRequestException() {
        when(passagerRepository.findById(30L)).thenReturn(Optional.of(imane));
        when(trajetRepository.findByIdWithDetails(1000L)).thenReturn(Optional.of(trajetHamid));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(30L, 1000L, StatutReservation.CONFIRMEE)).thenReturn(false);

        // Montée à Marrakech (ordre 3), descente à Settat (ordre 2)
        ReservationRequestDto request = new ReservationRequestDto(30L, 1000L, 104L, 103L, 1);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("doit être situé avant le point de descente");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Refus si le passager a déjà une réservation confirmée sur le même trajet -> 409")
    void create_PassengerAlreadyHasConfirmedReservation_ThrowsBusinessRuleException() {
        when(passagerRepository.findById(10L)).thenReturn(Optional.of(salma));
        when(trajetRepository.findByIdWithDetails(1000L)).thenReturn(Optional.of(trajetHamid));
        when(reservationRepository.existsByPassagerIdAndTrajetIdAndStatut(10L, 1000L, StatutReservation.CONFIRMEE)).thenReturn(true);

        ReservationRequestDto request = new ReservationRequestDto(10L, 1000L, 103L, 104L, 1);

        assertThatThrownBy(() -> reservationService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("une seule réservation confirmée");

        verify(reservationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Scénario 5 : Karim annule sa réservation 3 jours avant -> 204 ; trajet de nouveau PUBLIE")
    void annuler_Karim_3DaysBefore_TrajetRedevientPublie() {
        trajetHamid.setStatut(StatutTrajet.COMPLET);

        Reservation resKarim = new Reservation(karim, trajetHamid, pCasablanca, pMarrakech, 2, new BigDecimal("160.00"));
        resKarim.setId(502L);

        when(reservationRepository.findByIdWithDetails(502L)).thenReturn(Optional.of(resKarim));

        reservationService.annuler(502L, 20L);

        assertThat(resKarim.getStatut()).isEqualTo(StatutReservation.ANNULEE);
        assertThat(trajetHamid.getStatut()).isEqualTo(StatutTrajet.PUBLIE);
        verify(reservationRepository, times(1)).save(resKarim);
        verify(trajetRepository, times(1)).save(trajetHamid);
    }

    @Test
    @DisplayName("Scénario 10 : Salma annule 2 heures avant le départ -> 409 (délai de 24h dépassé)")
    void annuler_Salma_2HoursBeforeDeparture_ThrowsBusinessRuleException() {
        // Trajet dans 2 heures seulement
        trajetHamid.setDateDepart(LocalDateTime.now().plusHours(2));

        Reservation resSalma = new Reservation(salma, trajetHamid, pSettat, pMarrakech, 1, new BigDecimal("50.00"));
        resSalma.setId(501L);

        when(reservationRepository.findByIdWithDetails(501L)).thenReturn(Optional.of(resSalma));

        assertThatThrownBy(() -> reservationService.annuler(501L, 10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("24 heures avant le départ est dépassé");

        assertThat(resSalma.getStatut()).isEqualTo(StatutReservation.CONFIRMEE);
    }

    @Test
    @DisplayName("Refus d'annulation si le demandeur n'est pas le passager propriétaire -> 403")
    void annuler_NotOwner_ThrowsForbiddenOperationException() {
        Reservation resSalma = new Reservation(salma, trajetHamid, pSettat, pMarrakech, 1, new BigDecimal("50.00"));
        resSalma.setId(501L);

        when(reservationRepository.findByIdWithDetails(501L)).thenReturn(Optional.of(resSalma));

        assertThatThrownBy(() -> reservationService.annuler(501L, 20L)) // Karim essaie d'annuler la réservation de Salma
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("pas autorisé à annuler");
    }
}
