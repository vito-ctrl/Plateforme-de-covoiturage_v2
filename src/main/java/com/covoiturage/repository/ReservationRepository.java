package com.covoiturage.repository;

import com.covoiturage.entity.Reservation;
import com.covoiturage.enums.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByPassagerId(Long passagerId);

    List<Reservation> findByTrajetId(Long trajetId);

    List<Reservation> findByTrajetIdAndStatut(Long trajetId, StatutReservation statut);

    boolean existsByPassagerIdAndTrajetIdAndStatut(Long passagerId, Long trajetId, StatutReservation statut);

    @Query("SELECT r FROM Reservation r " +
           "LEFT JOIN FETCH r.passager " +
           "LEFT JOIN FETCH r.trajet t " +
           "LEFT JOIN FETCH r.pointMontee " +
           "LEFT JOIN FETCH r.pointDescente " +
           "WHERE r.id = :id")
    Optional<Reservation> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT r FROM Reservation r " +
           "LEFT JOIN FETCH r.passager " +
           "LEFT JOIN FETCH r.trajet t " +
           "LEFT JOIN FETCH r.pointMontee " +
           "LEFT JOIN FETCH r.pointDescente " +
           "WHERE r.passager.id = :passagerId " +
           "ORDER BY r.dateReservation DESC")
    List<Reservation> findByPassagerIdWithDetails(@Param("passagerId") Long passagerId);

    @Query("SELECT r FROM Reservation r " +
           "LEFT JOIN FETCH r.passager " +
           "LEFT JOIN FETCH r.trajet t " +
           "LEFT JOIN FETCH r.pointMontee " +
           "LEFT JOIN FETCH r.pointDescente " +
           "WHERE t.id = :trajetId " +
           "ORDER BY r.dateReservation DESC")
    List<Reservation> findByTrajetIdWithDetails(@Param("trajetId") Long trajetId);
}
