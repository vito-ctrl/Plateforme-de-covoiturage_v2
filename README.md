# Plateforme de Covoiturage Multi-Étapes - Backend REST API

Bienvenue sur le projet de **Plateforme de Covoiturage Multi-Étapes** développé avec **Spring Boot 3**, **Java 17**, **PostgreSQL** et **Spring Data JPA**.

Ce projet a été initialisé à **~35% (socle d'architecture, entités du domaine, gestion d'erreurs, conducteurs, passagers, véhicules et tests unitaires)** pour vous fournir une base saine, claire et facilement compréhensible en tant que développeur débutant.

---

## 📋 Table des Matières
1. [Ce qui a été réalisé (~35% du projet)](#ce-qui-a-été-réalisé)
2. [Architecture et Organisation du Code](#architecture-et-organisation-du-code)
3. [Démarrage Rapide](#démarrage-rapide)
4. [Documentation Swagger UI](#documentation-swagger-ui)
5. [Feuille de Route pour terminer le projet (les 65% restants)](#feuille-de-route-pour-terminer-le-projet)
6. [Historique des Commits Git](#historique-des-commits-git)

---

## 🚀 1. Ce qui a été réalisé

### A. Socle Technique & Configuration
- **Spring Boot 3.3.5 / Java 17** avec Maven.
- **Docker Compose** (`docker-compose.yml`) pour démarrer PostgreSQL 16 en une commande.
- **SpringDoc OpenAPI (Swagger UI)** pour tester facilement tous les endpoints depuis le navigateur.
- Configuration `application.yml` prête pour PostgreSQL et profil H2 mémoire pour les tests unitaires.

### B. Modèle de Données Complet (JPA Entities & Enums)
Toutes les entités du sujet sont créées avec leurs relations bidirectionnelles, cascades et contraintes :
- `Conducteur` : profil, email unique, numéro de permis unique, liste de véhicules et trajets.
- `Passager` : profil, email unique, historique des réservations.
- `Vehicule` : marque, modèle, immatriculation unique, capacité (1 à 8 places), conducteur propriétaire.
- `Trajet` : conducteur, véhicule, villes départ/arrivée, date de départ, places proposées, statut, points d'arrêt ordonnés, calcul dynamique des places restantes (`getPlacesRestantes()`).
- `PointArret` : trajet parent, ville, ordre (0 = départ), heure de passage, prix depuis le départ (`BigDecimal`).
- `Reservation` : passager, trajet, point de montée, point de descente, nombre de places, montant total, statut.
- Enums : `StatutTrajet` (`PUBLIE`, `COMPLET`, `TERMINE`, `ANNULE`), `StatutReservation` (`CONFIRMEE`, `ANNULEE`).

### C. Gestion Centralisée des Exceptions (RFC 7807 ProblemDetail)
La classe `@RestControllerAdvice` (`GlobalExceptionHandler`) capture et formate toutes les erreurs :
- **400 (Bad Request)** : `MethodArgumentNotValidException` (Bean Validation) et `BadRequestException`.
- **403 (Forbidden)** : `ForbiddenOperationException` (action sur la ressource d'un autre utilisateur).
- **404 (Not Found)** : `ResourceNotFoundException` (ressource introuvable).
- **409 (Conflict)** : `BusinessRuleException` (règle métier violée : email doublon, trajet complet, etc.).
- **500 (Internal Server Error)** : Erreurs serveur inattendues.
- **Logs SLF4J** : `INFO` pour les actions métier réussies, `WARN` pour les règles refusées.

### D. Modules Métier Implémentés à 100% (CRUD + Validation + DTO Records + MapStruct)
1. **Gestion des Conducteurs (`ConducteurController`, `ConducteurService`, `ConducteurMapper`, `ConducteurRepository`)** :
   - Créer un conducteur (vérification unicité email et permis).
   - Consulter par ID, liste paginée avec tri.
   - Modifier son profil (avec contrôle des doublons).
   - Rechercher par mot-clé (nom, prénom ou email).
   - Supprimer un conducteur.
2. **Gestion des Passagers (`PassagerController`, `PassagerService`, `PassagerMapper`, `PassagerRepository`)** :
   - Créer un passager (vérification unicité email).
   - Consulter par ID, liste paginée.
   - Modifier son profil.
   - Rechercher par email.
   - Supprimer un passager.
3. **Gestion des Véhicules (`VehiculeController`, `VehiculeService`, `VehiculeMapper`, `VehiculeRepository`)** :
   - Ajouter un véhicule (capacité contrôlée entre 1 et 8 places, immatriculation unique, vérification du conducteur propriétaire).
   - Consulter un véhicule par ID.
   - Lister les véhicules d'un conducteur.
   - Modifier les informations d'un véhicule (interdiction de transférer le véhicule à un autre conducteur -> HTTP 403).
   - Supprimer un véhicule uniquement s'il n'est rattaché à aucun trajet (sinon -> HTTP 409).
4. **Repositories préparés** : `TrajetRepository`, `PointArretRepository`, `ReservationRepository`.

### E. Tests Unitaires (JUnit 5, Mockito, AssertJ)
12 tests unitaires exécutés et validés avec succès couvrant les cas nominaux et les règles refusées :
- `ConducteurServiceImplTest` : création, unicité email, unicité permis, 404 introuvable, recherche.
- `VehiculeServiceImplTest` : création, unicité immatriculation, capacité > 8 refusée, capacité < 1 refusée, refus de transfert de propriétaire (403), refus de suppression avec trajets (409).

---

## 🏛 2. Architecture et Organisation du Code

Le projet respecte l'architecture en couches stricte demandée :

```
src/main/java/com/covoiturage/
├── CovoiturageApplication.java    # Point d'entrée de l'application Spring Boot
├── config/
│   └── OpenApiConfig.java         # Configuration Swagger UI / OpenAPI 3
├── controller/                    # Couche Web REST (expose les endpoints HTTP)
│   ├── ConducteurController.java
│   ├── PassagerController.java
│   └── VehiculeController.java
├── dto/                           # Data Transfer Objects sous forme de records Java
│   ├── conducteur/
│   │   ├── ConducteurRequestDto.java
│   │   └── ConducteurResponseDto.java
│   ├── passager/
│   │   ├── PassagerRequestDto.java
│   │   └── PassagerResponseDto.java
│   └── vehicule/
│       ├── VehiculeRequestDto.java
│       └── VehiculeResponseDto.java
├── entity/                        # Entités JPA (tables de la base de données)
│   ├── Conducteur.java
│   ├── Passager.java
│   ├── PointArret.java
│   ├── Reservation.java
│   ├── Trajet.java
│   └── Vehicule.java
├── enums/                         # Énumérations métier
│   ├── StatutReservation.java
│   └── StatutTrajet.java
├── exception/                     # Exceptions personnalisées et Handler global
│   ├── BadRequestException.java
│   ├── BusinessRuleException.java
│   ├── ForbiddenOperationException.java
│   ├── GlobalExceptionHandler.java
│   └── ResourceNotFoundException.java
├── mapper/                        # Mappers MapStruct (conversion DTO <-> Entity)
│   ├── ConducteurMapper.java
│   ├── PassagerMapper.java
│   └── VehiculeMapper.java
├── repository/                    # Couche d'accès aux données (Spring Data JPA)
│   ├── ConducteurRepository.java
│   ├── PassagerRepository.java
│   ├── PointArretRepository.java
│   ├── ReservationRepository.java
│   ├── TrajetRepository.java
│   └── VehiculeRepository.java
└── service/                       # Couche métier (Interfaces & Implémentations)
    ├── ConducteurService.java
    ├── PassagerService.java
    ├── VehiculeService.java
    └── impl/
        ├── ConducteurServiceImpl.java
        ├── PassagerServiceImpl.java
        └── VehiculeServiceImpl.java
```

---

## ⚙️ 3. Démarrage Rapide

### 1. Démarrer PostgreSQL avec Docker Compose
Dans le terminal :
```bash
docker compose up -d
```
Cela lance un conteneur PostgreSQL nommé `covoiturage-postgres` sur le port `5432` avec la base `covoiturage_db`.

### 2. Compiler et Lancer l'Application
```bash
./mvnw clean compile
./mvnw spring-boot:run
```

### 3. Exécuter les Tests Unitaires
```bash
./mvnw test
```

---

## 📖 4. Documentation Swagger UI

Une fois l'application démarrée, ouvrez votre navigateur à l'adresse :
👉 **http://localhost:8080/swagger-ui.html**

Vous pourrez tester directement tous les endpoints créés :
- `/api/conducteurs` : POST, GET, PUT, DELETE, recherche
- `/api/passagers` : POST, GET, PUT, DELETE, recherche par email
- `/api/vehicules` : POST, GET, PUT, DELETE, lister par conducteur

---

## 🗺️ 5. Feuille de Route pour terminer le projet (les ~65% restants)

Voici le guide pas à pas pour continuer le projet sereinement :

### Étape 1 : DTOs pour Trajet et PointArret
- Créer `PointArretRequestDto(String ville, Integer ordre, LocalDateTime heurePassage, BigDecimal prixDepuisDepart)`.
- Créer `TrajetCreateDto(Long conducteurId, Long vehiculeId, Integer placesProposees, List<PointArretRequestDto> pointsArret)`.
- Créer `TrajetResponseDto(Long id, Long conducteurId, String conducteurNom, Long vehiculeId, String villeDepart, String villeArrivee, LocalDateTime dateDepart, Integer placesProposees, int placesRestantes, StatutTrajet statut, List<PointArretResponseDto> pointsArret)`.

### Étape 2 : Service de Publication d'un Trajet (`TrajetService`)
Implémenter la méthode `publierTrajet(TrajetCreateDto dto)` avec les règles de gestion :
1. Vérifier que le conducteur existe.
2. Vérifier que le véhicule existe et **appartient bien à ce conducteur** (sinon lever `ForbiddenOperationException` -> 403).
3. Vérifier que `placesProposees` est compris entre 1 et `vehicule.getCapacite()` (sinon lever `BadRequestException` -> 400).
4. Vérifier que la liste `pointsArret` contient au moins 2 points.
5. Trier les points par `ordre` :
   - Le premier (ordre 0) doit avoir `prixDepuisDepart = 0` et sa date de passage doit être dans le futur (`heurePassage.isAfter(LocalDateTime.now())`).
   - Les heures de passage doivent être **strictement croissantes** (`p[i].heurePassage < p[i+1].heurePassage`).
   - Les prix depuis le départ doivent être **strictement croissants** (`p[i].prix < p[i+1].prix`).
   - Chaque ville doit être unique sur le parcours.
6. Renseigner `villeDepart = points[0].ville` et `villeArrivee = points[dernier].ville`, `dateDepart = points[0].heurePassage`.
7. Enregistrer le trajet avec ses points d'arrêt (cascade activée).

### Étape 3 : Recherche de Trajets Multi-Étapes avec JPQL
Dans `TrajetRepository` :
- Écrire une requête JPQL ou une méthode de recherche qui prend `villeDepart`, `villeArrivee`, et une `date`.
- Vérifier qu'il existe dans le même trajet deux points d'arrêt `pDepart` et `pArrivee` tels que :
  - `pDepart.ville = :villeDepart`
  - `pArrivee.ville = :villeArrivee`
  - `pDepart.ordre < pArrivee.ordre` (respect du sens du trajet !)
  - `t.statut = StatutTrajet.PUBLIE`
- Calculer le prix du segment : `pArrivee.prixDepuisDepart - pDepart.prixDepuisDepart`.
- Filtrer les trajets qui ont assez de places restantes (`t.getPlacesRestantes() > 0`).

### Étape 4 : Gestion des Réservations (`ReservationService`)
1. **Réserver** :
   - Vérifier que le trajet est `PUBLIE`.
   - Vérifier que le passager n'a pas déjà une réservation `CONFIRMEE` sur ce trajet (sinon -> 409).
   - Vérifier que `pointMontee` et `pointDescente` appartiennent au trajet et `pointMontee.ordre < pointDescente.ordre` (sinon -> 400).
   - Calculer le prix unitaire : `pointDescente.prix - pointMontee.prix`.
   - Montant total = `prixUnitaire * nombrePlaces`.
   - Vérifier que `nombrePlaces <= trajet.getPlacesRestantes()` (sinon -> 409).
   - Créer la réservation en statut `CONFIRMEE`.
   - Si `trajet.getPlacesRestantes() == 0` : basculer le statut du trajet à `COMPLET` !
2. **Annuler une réservation** :
   - Seul le passager propriétaire peut annuler.
   - Vérifier le délai de 24h avant l'heure de départ (`dateDepart - now >= 24h`, sinon -> 409).
   - Passer la réservation à `ANNULEE`.
   - Si le trajet était `COMPLET`, il redevient automatiquement `PUBLIE` !

### Étape 5 : Cycle de Vie du Trajet (Conducteur)
- **Terminer un trajet** : accessible uniquement au conducteur propriétaire, après l'heure de départ (`LocalDateTime.now().isAfter(trajet.getDateDepart())`). Statut passe à `TERMINE`.
- **Annuler un trajet** : accessible au conducteur propriétaire si le trajet est `PUBLIE` ou `COMPLET`. Le trajet passe à `ANNULE` et **toutes ses réservations CONFIRMEE passent à ANNULEE dans la même transaction (`@Transactional`)**.

---

## 📜 6. Historique des Commits Git Réalisés

1. `feat: initial project structure, pom.xml, docker-compose and configuration`
2. `feat: domain entities and enums for carpooling platform`
3. `feat: centralized exception handling with ProblemDetail and custom exceptions`
4. `feat: driver (Conducteur) module with DTOs, mapper, repository, service and controller`
5. `feat: passenger (Passager) module with DTOs, mapper, repository, service and controller`
6. `feat: vehicle (Vehicule) module with validation rules and business logic`
7. `test: unit tests for driver and vehicle services with JUnit 5 and Mockito`
