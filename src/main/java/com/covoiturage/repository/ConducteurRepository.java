package com.covoiturage.repository;

import com.covoiturage.entity.Conducteur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConducteurRepository extends JpaRepository<Conducteur, Long> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByNumeroPermis(String numeroPermis);

    boolean existsByNumeroPermisAndIdNot(String numeroPermis, Long id);

    Optional<Conducteur> findByEmail(String email);

    @Query("SELECT c FROM Conducteur c WHERE " +
           "LOWER(c.nom) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.prenom) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(c.email) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Conducteur> search(@Param("query") String query);
}
