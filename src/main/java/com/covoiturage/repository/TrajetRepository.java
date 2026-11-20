package com.covoiturage.repository;

import com.covoiturage.entity.Trajet;
import com.covoiturage.enums.StatutTrajet;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TrajetRepository extends JpaRepository<Trajet, Long> {

    List<Trajet> findByConducteurId(Long conducteurId);

    List<Trajet> findByStatut(StatutTrajet statut);

    @Query("SELECT DISTINCT t FROM Trajet t " +
           "LEFT JOIN FETCH t.pointsArret " +
           "LEFT JOIN FETCH t.conducteur " +
           "LEFT JOIN FETCH t.vehicule " +
           "WHERE t.id = :id")
    Optional<Trajet> findByIdWithDetails(@Param("id") Long id);

    @Query(value = "SELECT t, p1, p2, " +
           "(p2.prixDepuisDepart - p1.prixDepuisDepart), " +
           "(t.placesProposees - COALESCE((SELECT SUM(r.nombrePlaces) FROM Reservation r WHERE r.trajet = t AND r.statut = com.covoiturage.enums.StatutReservation.CONFIRMEE), 0L)) " +
           "FROM Trajet t " +
           "JOIN t.pointsArret p1 " +
           "JOIN t.pointsArret p2 " +
           "WHERE LOWER(p1.ville) = LOWER(:villeDepart) " +
           "AND LOWER(p2.ville) = LOWER(:villeArrivee) " +
           "AND p1.ordre < p2.ordre " +
           "AND t.statut = com.covoiturage.enums.StatutTrajet.PUBLIE " +
           "AND p1.heurePassage >= :dateDebut " +
           "AND p1.heurePassage <= :dateFin " +
           "AND (t.placesProposees - COALESCE((SELECT SUM(r.nombrePlaces) FROM Reservation r WHERE r.trajet = t AND r.statut = com.covoiturage.enums.StatutReservation.CONFIRMEE), 0L)) > 0 " +
           "AND (:prixMax IS NULL OR (p2.prixDepuisDepart - p1.prixDepuisDepart) <= :prixMax) " +
           "ORDER BY p1.heurePassage ASC",
           countQuery = "SELECT count(t) FROM Trajet t " +
           "JOIN t.pointsArret p1 " +
           "JOIN t.pointsArret p2 " +
           "WHERE LOWER(p1.ville) = LOWER(:villeDepart) " +
           "AND LOWER(p2.ville) = LOWER(:villeArrivee) " +
           "AND p1.ordre < p2.ordre " +
           "AND t.statut = com.covoiturage.enums.StatutTrajet.PUBLIE " +
           "AND p1.heurePassage >= :dateDebut " +
           "AND p1.heurePassage <= :dateFin " +
           "AND (t.placesProposees - COALESCE((SELECT SUM(r.nombrePlaces) FROM Reservation r WHERE r.trajet = t AND r.statut = com.covoiturage.enums.StatutReservation.CONFIRMEE), 0L)) > 0 " +
           "AND (:prixMax IS NULL OR (p2.prixDepuisDepart - p1.prixDepuisDepart) <= :prixMax)")
    Page<Object[]> searchTrajets(
            @Param("villeDepart") String villeDepart,
            @Param("villeArrivee") String villeArrivee,
            @Param("dateDebut") LocalDateTime dateDebut,
            @Param("dateFin") LocalDateTime dateFin,
            @Param("prixMax") BigDecimal prixMax,
            Pageable pageable
    );
}
