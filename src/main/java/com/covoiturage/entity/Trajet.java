package com.covoiturage.entity;

import com.covoiturage.enums.StatutReservation;
import com.covoiturage.enums.StatutTrajet;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trajets")
public class Trajet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conducteur_id", nullable = false)
    private Conducteur conducteur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicule_id", nullable = false)
    private Vehicule vehicule;

    @Column(name = "ville_depart", nullable = false, length = 100)
    private String villeDepart;

    @Column(name = "ville_arrivee", nullable = false, length = 100)
    private String villeArrivee;

    @Column(name = "date_depart", nullable = false)
    private LocalDateTime dateDepart;

    @Column(name = "places_proposees", nullable = false)
    private Integer placesProposees;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutTrajet statut = StatutTrajet.PUBLIE;

    @OneToMany(mappedBy = "trajet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<PointArret> pointsArret = new ArrayList<>();

    @OneToMany(mappedBy = "trajet", cascade = CascadeType.ALL)
    private List<Reservation> reservations = new ArrayList<>();

    public Trajet() {
    }

    public Trajet(Conducteur conducteur, Vehicule vehicule, String villeDepart, String villeArrivee,
                  LocalDateTime dateDepart, Integer placesProposees) {
        this.conducteur = conducteur;
        this.vehicule = vehicule;
        this.villeDepart = villeDepart;
        this.villeArrivee = villeArrivee;
        this.dateDepart = dateDepart;
        this.placesProposees = placesProposees;
        this.statut = StatutTrajet.PUBLIE;
    }

    /**
     * Ajoute un point d'arrêt en maintenant la cohérence bidirectionnelle.
     */
    public void addPointArret(PointArret pointArret) {
        pointsArret.add(pointArret);
        pointArret.setTrajet(this);
    }

    public void removePointArret(PointArret pointArret) {
        pointsArret.remove(pointArret);
        pointArret.setTrajet(null);
    }

    public void addReservation(Reservation reservation) {
        reservations.add(reservation);
        reservation.setTrajet(this);
    }

    /**
     * Règle métier critique :
     * Places restantes = places proposées - somme des places des réservations CONFIRMEE.
     * Les places restantes sont toujours calculées, jamais stockées en base.
     */
    public int getPlacesRestantes() {
        int placesOccupees = reservations.stream()
                .filter(r -> r.getStatut() == StatutReservation.CONFIRMEE)
                .mapToInt(Reservation::getNombrePlaces)
                .sum();
        return Math.max(0, placesProposees - placesOccupees);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Conducteur getConducteur() {
        return conducteur;
    }

    public void setConducteur(Conducteur conducteur) {
        this.conducteur = conducteur;
    }

    public Vehicule getVehicule() {
        return vehicule;
    }

    public void setVehicule(Vehicule vehicule) {
        this.vehicule = vehicule;
    }

    public String getVilleDepart() {
        return villeDepart;
    }

    public void setVilleDepart(String villeDepart) {
        this.villeDepart = villeDepart;
    }

    public String getVilleArrivee() {
        return villeArrivee;
    }

    public void setVilleArrivee(String villeArrivee) {
        this.villeArrivee = villeArrivee;
    }

    public LocalDateTime getDateDepart() {
        return dateDepart;
    }

    public void setDateDepart(LocalDateTime dateDepart) {
        this.dateDepart = dateDepart;
    }

    public Integer getPlacesProposees() {
        return placesProposees;
    }

    public void setPlacesProposees(Integer placesProposees) {
        this.placesProposees = placesProposees;
    }

    public StatutTrajet getStatut() {
        return statut;
    }

    public void setStatut(StatutTrajet statut) {
        this.statut = statut;
    }

    public List<PointArret> getPointsArret() {
        return pointsArret;
    }

    public void setPointsArret(List<PointArret> pointsArret) {
        this.pointsArret = pointsArret;
    }

    public List<Reservation> getReservations() {
        return reservations;
    }

    public void setReservations(List<Reservation> reservations) {
        this.reservations = reservations;
    }
}
