package com.covoiturage.service.impl;

import com.covoiturage.dto.conducteur.ConducteurResponseDto;
import com.covoiturage.dto.pointarret.PointArretRequestDto;
import com.covoiturage.dto.pointarret.PointArretResponseDto;
import com.covoiturage.dto.trajet.TrajetRequestDto;
import com.covoiturage.dto.trajet.TrajetResponseDto;
import com.covoiturage.dto.vehicule.VehiculeResponseDto;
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
import com.covoiturage.mapper.ConducteurMapper;
import com.covoiturage.mapper.PointArretMapper;
import com.covoiturage.mapper.ReservationMapper;
import com.covoiturage.mapper.TrajetMapper;
import com.covoiturage.mapper.VehiculeMapper;
import com.covoiturage.repository.ConducteurRepository;
import com.covoiturage.repository.ReservationRepository;
import com.covoiturage.repository.TrajetRepository;
import com.covoiturage.repository.VehiculeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitaires - TrajetService")
class TrajetServiceImplTest {

    @Mock
    private TrajetRepository trajetRepository;

    @Mock
    private ConducteurRepository conducteurRepository;

    @Mock
    private VehiculeRepository vehiculeRepository;

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private TrajetMapper trajetMapper;

    @Mock
    private PointArretMapper pointArretMapper;

    @Mock
    private ConducteurMapper conducteurMapper;

    @Mock
    private VehiculeMapper vehiculeMapper;

    @Mock
    private ReservationMapper reservationMapper;

    @InjectMocks
    private TrajetServiceImpl trajetService;

    private Conducteur hamid;
    private Conducteur autreConducteur;
    private Vehicule daciaLogan;
    private TrajetRequestDto validTrajetRequest;
    private LocalDateTime baseTime;

    @BeforeEach
    void setUp() {
        hamid = new Conducteur("Alami", "Hamid", "hamid@example.com", "0611223344", "PERMIS-HAMID");
        hamid.setId(1L);

        autreConducteur = new Conducteur("Bennani", "Ali", "ali@example.com", "0699887766", "PERMIS-ALI");
        autreConducteur.setId(2L);

        daciaLogan = new Vehicule("Dacia", "Logan", "12345-A-1", "Gris", 4, hamid);
        daciaLogan.setId(10L);

        baseTime = LocalDateTime.now().plusDays(2);

        List<PointArretRequestDto> points = List.of(
                new PointArretRequestDto("Rabat", 0, baseTime, BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, baseTime.plusHours(1).plusMinutes(15), new BigDecimal("40.00")),
                new PointArretRequestDto("Settat", 2, baseTime.plusHours(2).plusMinutes(15), new BigDecimal("70.00")),
                new PointArretRequestDto("Marrakech", 3, baseTime.plusHours(4).plusMinutes(30), new BigDecimal("120.00"))
        );

        validTrajetRequest = new TrajetRequestDto(1L, 10L, 3, points);
    }

    @Test
    @DisplayName("Publication d'un trajet avec succès (cas nominal Hamid Rabat -> Marrakech)")
    void create_Success() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(daciaLogan));
        when(pointArretMapper.toEntity(any())).thenAnswer(invocation -> {
            PointArretRequestDto dto = invocation.getArgument(0);
            return new PointArret(dto.ville(), dto.ordre(), dto.heurePassage(), dto.prixDepuisDepart());
        });
        when(trajetRepository.save(any(Trajet.class))).thenAnswer(invocation -> {
            Trajet t = invocation.getArgument(0);
            t.setId(100L);
            return t;
        });

        TrajetResponseDto responseDto = new TrajetResponseDto(
                100L, null, null, "Rabat", "Marrakech", baseTime, 3, 3, StatutTrajet.PUBLIE, List.of()
        );
        when(trajetMapper.toDto(any(Trajet.class))).thenReturn(responseDto);

        TrajetResponseDto result = trajetService.create(validTrajetRequest);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(100L);
        assertThat(result.villeDepart()).isEqualTo("Rabat");
        assertThat(result.villeArrivee()).isEqualTo("Marrakech");
        verify(trajetRepository, times(1)).save(any(Trajet.class));
    }

    @Test
    @DisplayName("Scénario 7 : Hamid propose 5 places dans un véhicule d'une capacité de 4 -> 400")
    void create_ExceedsVehicleCapacity_ThrowsBadRequestException() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(daciaLogan));

        TrajetRequestDto invalidDto = new TrajetRequestDto(1L, 10L, 5, validTrajetRequest.pointsArret());

        assertThatThrownBy(() -> trajetService.create(invalidDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("4 places au maximum");

        verify(trajetRepository, never()).save(any());
    }

    @Test
    @DisplayName("Scénario 8 : Hamid publie avec le véhicule d'un autre conducteur -> 403")
    void create_VehicleBelongsToOtherDriver_ThrowsForbiddenOperationException() {
        Vehicule vehiculeAutre = new Vehicule("Renault", "Clio", "55555-B-1", "Noir", 4, autreConducteur);
        vehiculeAutre.setId(20L);

        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(20L)).thenReturn(Optional.of(vehiculeAutre));

        TrajetRequestDto invalidDto = new TrajetRequestDto(1L, 20L, 3, validTrajetRequest.pointsArret());

        assertThatThrownBy(() -> trajetService.create(invalidDto))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("propres véhicules");

        verify(trajetRepository, never()).save(any());
    }

    @Test
    @DisplayName("Refus si le premier point d'arrêt n'a pas un prix de 0 DH -> 400")
    void create_FirstPointPriceNotZero_ThrowsBadRequestException() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(daciaLogan));

        List<PointArretRequestDto> points = List.of(
                new PointArretRequestDto("Rabat", 0, baseTime, new BigDecimal("10.00")),
                new PointArretRequestDto("Marrakech", 1, baseTime.plusHours(4), new BigDecimal("120.00"))
        );
        TrajetRequestDto invalidDto = new TrajetRequestDto(1L, 10L, 3, points);

        assertThatThrownBy(() -> trajetService.create(invalidDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("0 DH");
    }

    @Test
    @DisplayName("Refus si l'heure de départ est dans le passé -> 400")
    void create_DepartureTimeInPast_ThrowsBadRequestException() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(daciaLogan));

        List<PointArretRequestDto> points = List.of(
                new PointArretRequestDto("Rabat", 0, LocalDateTime.now().minusHours(1), BigDecimal.ZERO),
                new PointArretRequestDto("Marrakech", 1, baseTime.plusHours(4), new BigDecimal("120.00"))
        );
        TrajetRequestDto invalidDto = new TrajetRequestDto(1L, 10L, 3, points);

        assertThatThrownBy(() -> trajetService.create(invalidDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("futur");
    }

    @Test
    @DisplayName("Refus si les heures de passage ne sont pas strictement croissantes -> 400")
    void create_NonIncreasingPassageTimes_ThrowsBadRequestException() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(daciaLogan));

        List<PointArretRequestDto> points = List.of(
                new PointArretRequestDto("Rabat", 0, baseTime, BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, baseTime.minusMinutes(30), new BigDecimal("40.00")),
                new PointArretRequestDto("Marrakech", 2, baseTime.plusHours(4), new BigDecimal("120.00"))
        );
        TrajetRequestDto invalidDto = new TrajetRequestDto(1L, 10L, 3, points);

        assertThatThrownBy(() -> trajetService.create(invalidDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("strictement croissantes");
    }

    @Test
    @DisplayName("Refus si les prix ne sont pas strictement croissants -> 400")
    void create_NonIncreasingPrices_ThrowsBadRequestException() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(daciaLogan));

        List<PointArretRequestDto> points = List.of(
                new PointArretRequestDto("Rabat", 0, baseTime, BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, baseTime.plusHours(1), new BigDecimal("40.00")),
                new PointArretRequestDto("Settat", 2, baseTime.plusHours(2), new BigDecimal("30.00")),
                new PointArretRequestDto("Marrakech", 3, baseTime.plusHours(4), new BigDecimal("120.00"))
        );
        TrajetRequestDto invalidDto = new TrajetRequestDto(1L, 10L, 3, points);

        assertThatThrownBy(() -> trajetService.create(invalidDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("strictement croissants");
    }

    @Test
    @DisplayName("Refus si une ville apparaît plus d'une fois sur le parcours -> 400")
    void create_DuplicateCity_ThrowsBadRequestException() {
        when(conducteurRepository.findById(1L)).thenReturn(Optional.of(hamid));
        when(vehiculeRepository.findById(10L)).thenReturn(Optional.of(daciaLogan));

        List<PointArretRequestDto> points = List.of(
                new PointArretRequestDto("Rabat", 0, baseTime, BigDecimal.ZERO),
                new PointArretRequestDto("Casablanca", 1, baseTime.plusHours(1), new BigDecimal("40.00")),
                new PointArretRequestDto("Rabat", 2, baseTime.plusHours(2), new BigDecimal("70.00")),
                new PointArretRequestDto("Marrakech", 3, baseTime.plusHours(4), new BigDecimal("120.00"))
        );
        TrajetRequestDto invalidDto = new TrajetRequestDto(1L, 10L, 3, points);

        assertThatThrownBy(() -> trajetService.create(invalidDto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Une ville ne peut apparaître qu'une seule fois");
    }

    @Test
    @DisplayName("Scénario 9 : Hamid termine le trajet avant 17:00 le jour du départ -> 409")
    void terminerTrajet_BeforeDepartureTime_ThrowsBusinessRuleException() {
        Trajet trajet = new Trajet();
        trajet.setId(100L);
        trajet.setConducteur(hamid);
        trajet.setDateDepart(LocalDateTime.now().plusHours(3));
        trajet.setStatut(StatutTrajet.PUBLIE);

        when(trajetRepository.findById(100L)).thenReturn(Optional.of(trajet));

        assertThatThrownBy(() -> trajetService.terminerTrajet(100L, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("après son heure de départ");
    }

    @Test
    @DisplayName("Terminer un trajet après l'heure de départ par le conducteur -> succès")
    void terminerTrajet_AfterDepartureTime_Success() {
        Trajet trajet = new Trajet();
        trajet.setId(100L);
        trajet.setConducteur(hamid);
        trajet.setDateDepart(LocalDateTime.now().minusHours(1));
        trajet.setStatut(StatutTrajet.PUBLIE);

        when(trajetRepository.findById(100L)).thenReturn(Optional.of(trajet));
        when(trajetRepository.save(trajet)).thenReturn(trajet);
        when(trajetMapper.toDto(trajet)).thenReturn(new TrajetResponseDto(
                100L, null, null, "Rabat", "Marrakech", trajet.getDateDepart(), 3, 3, StatutTrajet.TERMINE, List.of()
        ));

        TrajetResponseDto result = trajetService.terminerTrajet(100L, 1L);

        assertThat(trajet.getStatut()).isEqualTo(StatutTrajet.TERMINE);
        assertThat(result.statut()).isEqualTo(StatutTrajet.TERMINE);
    }

    @Test
    @DisplayName("Scénario 11 : Hamid annule un trajet qui a deux réservations -> 204 ; ensemble annulé")
    void annulerTrajet_WithConfirmedReservations_CancelsTogether() {
        Trajet trajet = new Trajet();
        trajet.setId(100L);
        trajet.setConducteur(hamid);
        trajet.setStatut(StatutTrajet.PUBLIE);

        Reservation res1 = new Reservation();
        res1.setId(1L);
        res1.setStatut(StatutReservation.CONFIRMEE);

        Reservation res2 = new Reservation();
        res2.setId(2L);
        res2.setStatut(StatutReservation.CONFIRMEE);

        List<Reservation> reservations = new ArrayList<>(List.of(res1, res2));

        when(trajetRepository.findById(100L)).thenReturn(Optional.of(trajet));
        when(reservationRepository.findByTrajetIdAndStatut(100L, StatutReservation.CONFIRMEE)).thenReturn(reservations);

        trajetService.annulerTrajet(100L, 1L);

        assertThat(trajet.getStatut()).isEqualTo(StatutTrajet.ANNULE);
        assertThat(res1.getStatut()).isEqualTo(StatutReservation.ANNULEE);
        assertThat(res2.getStatut()).isEqualTo(StatutReservation.ANNULEE);
        verify(trajetRepository, times(1)).save(trajet);
        verify(reservationRepository, times(1)).saveAll(reservations);
    }

    @Test
    @DisplayName("Refus d'annulation si le demandeur n'est pas le conducteur propriétaire -> 403")
    void annulerTrajet_NotOwner_ThrowsForbiddenOperationException() {
        Trajet trajet = new Trajet();
        trajet.setId(100L);
        trajet.setConducteur(hamid);

        when(trajetRepository.findById(100L)).thenReturn(Optional.of(trajet));

        assertThatThrownBy(() -> trajetService.annulerTrajet(100L, 2L))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("conducteur propriétaire");
    }
}
