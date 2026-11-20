package com.covoiturage.repository;

import com.covoiturage.entity.Trajet;
import com.covoiturage.enums.StatutTrajet;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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

}
