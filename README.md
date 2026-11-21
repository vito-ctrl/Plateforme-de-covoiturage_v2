# Plateforme de Covoiturage Multi-Étapes - Backend REST API

Bienvenue sur le projet de **Plateforme de Covoiturage Multi-Étapes** développé avec **Spring Boot**, **Java 17**, **PostgreSQL** et **Spring Data JPA**.

Ce projet respecte scrupuleusement l'architecture en couches standard de Spring Boot (`Controller` -> `Service` -> `Repository` -> `Entity` / `DTO` Records / `MapStruct`), avec une validation stricte des règles métier et une gestion centralisée des erreurs (RFC 7807 `ProblemDetail`).

---

## 📋 Table des Matières
1. [Fonctionnalités Principales Implémentées](#-1-fonctionnalités-principales-implémentées)
2. [Architecture et Organisation du Projet](#-2-architecture-et-organisation-du-projet)
3. [Règles Métier et Scénarios de Validation](#-3-règles-métier-et-scénarios-de-validation)
4. [Démarrage Rapide](#-4-démarrage-rapide)
5. [Documentation des Endpoints REST & Swagger UI](#-5-documentation-des-endpoints-rest--swagger-ui)
6. [Tests Unitaires (JUnit 5 & Mockito)](#-6-tests-unitaires-junit-5--mockito)
7. [Collection Postman](#-7-collection-postman)

---

## 🚀 1. Fonctionnalités Principales Implémentées

### A. Gestion des Conducteurs (`/api/conducteurs`)
- Création d'un conducteur avec validation de l'unicité de l'email et du numéro de permis.
- Consultation par ID, consultation paginée avec tri.
- Modification du profil avec vérification des doublons.
- Recherche multicritère (nom, prénom, email).
- Consultation des trajets publiés par un conducteur (`/api/conducteurs/{id}/trajets`).

### B. Gestion des Passagers (`/api/passagers`)
- Création d'un passager avec unicité de l'email.
- Consultation par ID, consultation paginée.
- Modification du profil.
- Recherche par email.
- Consultation de l'historique complet des réservations d'un passager (`/api/passagers/{id}/reservations`).

### C. Gestion des Véhicules (`/api/vehicules`)
- Ajout d'un véhicule rattaché à un conducteur avec contrôle strict de la capacité (1 à 8 places passagers).
- Unicité de l'immatriculation.
- Interdiction formelle de changer le conducteur propriétaire (`HTTP 403`).
- Suppression d'un véhicule uniquement s'il n'est rattaché à aucun trajet existant (`HTTP 409`).

### D. Publication et Cycle de Vie des Trajets (`/api/trajets`)
- **Publication multi-étapes** :
  - Vérification de l'appartenance du véhicule au conducteur (`HTTP 403`).
  - Capacité du véhicule respectée : `1 <= placesProposees <= capacite` (`HTTP 400`).
  - Au moins 2 points d'arrêt ordonnés (départ à l'ordre 0, arrivée au dernier ordre).
  - Le premier point d'arrêt a obligatoirement un prix de `0 DH` et une date/heure dans le futur (`HTTP 400`).
  - Heures de passage et prix depuis le départ strictement croissants (`HTTP 400`).
  - Unicité absolue des villes traversées sur le parcours (`HTTP 400`).
  - Renseignement automatique des villes de départ/arrivée et de la date de départ.
- **Recherche de trajets multi-étapes en une seule requête JPQL** :
  - Recherche par ville de départ, ville d'arrivée et date.
  - Vérification du sens du trajet (`ordreDepart < ordreArrivee`).
  - Calcul dynamique du prix du segment (`prixArrivee - prixDepart`).
  - Filtre sur le prix max du segment recherché (`prixMax`).
  - Filtre automatique sur les trajets avec places disponibles (`placesRestantes > 0`).
  - Résultats triés par heure de départ et paginés.
- **Cycle de vie du trajet** :
  - **Terminer un trajet** : accessible uniquement au conducteur propriétaire, après l'heure de départ (`HTTP 409` si tenté avant l'heure).
  - **Annuler un trajet** : accessible uniquement au conducteur propriétaire ; annule le trajet (`ANNULE`) et **l'ensemble de ses réservations confirmées passent à `ANNULEE` dans la même transaction (`@Transactional`)** (`HTTP 204`).

### E. Gestion des Réservations (`/api/reservations`)
- **Réservation de places** :
  - Uniquement sur un trajet en statut `PUBLIE` (`HTTP 409`).
  - Contrôle qu'un passager ne possède pas déjà une réservation confirmée sur le trajet (`HTTP 409`).
  - Montée avant la descente (`ordreMontee < ordreDescente`) (`HTTP 400`).
  - Calcul automatique du montant total : `(prixDescente - prixMontee) * nombrePlaces`.
  - Contrôle du nombre de places disponibles (`placesRestantes >= nombrePlaces`).
  - **Transition automatique d'état** : si la réservation consomme les dernières places restantes, le trajet bascule automatiquement en statut `COMPLET`.
- **Annulation d'une réservation** :
  - Réservé au passager propriétaire (`HTTP 403`).
  - Règle de rétractation : annulation possible **au plus tard 24 heures avant l'heure de départ** (`HTTP 409` si le délai est dépassé).
  - **Transition automatique d'état** : si le trajet était `COMPLET`, la libération de la place le fait repasser automatiquement en statut `PUBLIE`.

---

## 🏛 2. Architecture et Organisation du Projet

Le projet applique rigoureusement les conventions Spring Boot professionnelles :

```
src/main/java/com/covoiturage/
├── CovoiturageApplication.java    # Classe principale
├── config/
│   └── OpenApiConfig.java         # Configuration Swagger UI (OpenAPI 3)
├── controller/                    # Endpoints REST (@RestController)
│   ├── ConducteurController.java
│   ├── PassagerController.java
│   ├── VehiculeController.java
│   ├── TrajetController.java
│   └── ReservationController.java
├── dto/                           # Data Transfer Objects sous forme de Java Records
│   ├── conducteur/
│   ├── passager/
│   ├── vehicule/
│   ├── pointarret/
│   │   ├── PointArretRequestDto.java
│   │   └── PointArretResponseDto.java
│   ├── trajet/
│   │   ├── TrajetRequestDto.java
│   │   ├── TrajetResponseDto.java
│   │   └── TrajetSearchResponseDto.java
│   └── reservation/
│       ├── ReservationRequestDto.java
│       └── ReservationResponseDto.java
├── entity/                        # Entités JPA (Hibernate)
│   ├── Conducteur.java
│   ├── Passager.java
│   ├── Vehicule.java
│   ├── Trajet.java
│   ├── PointArret.java
│   └── Reservation.java
├── enums/                         # Statuts métier
│   ├── StatutTrajet.java          # PUBLIE, COMPLET, TERMINE, ANNULE
│   └── StatutReservation.java     # CONFIRMEE, ANNULEE
├── exception/                     # Exceptions personnalisées et Handler RFC 7807
│   ├── BadRequestException.java          # 400 Bad Request
│   ├── ForbiddenOperationException.java  # 403 Forbidden
│   ├── ResourceNotFoundException.java    # 404 Not Found
│   ├── BusinessRuleException.java        # 409 Conflict
│   └── GlobalExceptionHandler.java       # @RestControllerAdvice ProblemDetail
├── mapper/                        # Mappers MapStruct
│   ├── ConducteurMapper.java
│   ├── PassagerMapper.java
│   ├── VehiculeMapper.java
│   ├── PointArretMapper.java
│   ├── TrajetMapper.java
│   └── ReservationMapper.java
├── repository/                    # Spring Data JPA Repositories
│   ├── ConducteurRepository.java
│   ├── PassagerRepository.java
│   ├── VehiculeRepository.java
│   ├── TrajetRepository.java
│   ├── PointArretRepository.java
│   └── ReservationRepository.java
└── service/                       # Interfaces & Implémentations métier (@Transactional)
    ├── ConducteurService.java / ConducteurServiceImpl.java
    ├── PassagerService.java   / PassagerServiceImpl.java
    ├── VehiculeService.java   / VehiculeServiceImpl.java
    ├── TrajetService.java     / TrajetServiceImpl.java
    └── ReservationService.java / ReservationServiceImpl.java
```

---

## 🎯 3. Règles Métier et Scénarios de Validation

Les **11 scénarios critiques** demandés dans le brief sont intégralement validés par les tests unitaires et la collection Postman :

| # | Scénario | Résultat Attendu | Statut HTTP | Implémentation |
|---|---|---|---|---|
| 1 | Salma réserve 1 place Settat → Marrakech | Montant : 50 DH ; 2 places restantes | `201 Created` | Validé |
| 2 | Karim recherche Settat → Casablanca | Le trajet de Hamid n'apparaît pas (mauvais sens) | `200 OK` (0 résultat) | Validé (ordre respecté en JPQL) |
| 3 | Karim réserve 2 places Casablanca → Marrakech | Montant : 160 DH ; Trajet DEVIENT COMPLET | `201 Created` | Validé (bascule auto à `COMPLET`) |
| 4 | Imane réserve 1 place sur le trajet complet | Refus : trajet complet ou places insuffisantes | `409 Conflict` | Validé |
| 5 | Karim annule sa réservation 3 jours avant | Réservation annulée ; Trajet REDEVIENT PUBLIE | `204 No Content` | Validé (bascule auto à `PUBLIE`) |
| 6 | Imane réserve avec montée à Marrakech et descente à Settat | Refus : montée située après la descente | `400 Bad Request` | Validé (`ordreMontee < ordreDescente`) |
| 7 | Hamid propose 5 places dans un véhicule de capacité 4 | Refus : 4 places passagers maximum | `400 Bad Request` | Validé (`places <= capacite`) |
| 8 | Hamid publie avec le véhicule d'un autre conducteur | Refus : véhicule n'appartient pas au conducteur | `403 Forbidden` | Validé |
| 9 | Hamid termine le trajet avant l'heure de départ | Refus : uniquement après l'heure de départ | `409 Conflict` | Validé (`now.isAfter(dateDepart)`) |
| 10 | Salma annule 2 heures avant le départ | Refus : délai de 24 heures dépassé | `409 Conflict` | Validé (`delai >= 24h`) |
| 11 | Hamid annule un trajet ayant deux réservations | Trajet et réservations annulés ensemble | `204 No Content` | Validé en bloc (`@Transactional`) |

---

## ⚙️ 4. Démarrage Rapide

### 1. Démarrer la Base de Données PostgreSQL
```bash
docker compose up -d
```
Cela démarre un conteneur PostgreSQL 16 sur le port `5432` avec la base `covoiturage_db` (`user: postgres`, `password: postgres`).

### 2. Compiler et Lancer l'Application
```bash
./mvnw clean compile
./mvnw spring-boot:run
```
L'application démarre sur le port `8080`.

---

## 📖 5. Documentation des Endpoints REST & Swagger UI

Accédez à la documentation interactive OpenAPI Swagger UI directement dans votre navigateur :
👉 **http://localhost:8080/swagger-ui.html**

### Synthèse des Endpoints REST :

#### Conducteurs :
- `POST /api/conducteurs` : Créer un conducteur
- `GET /api/conducteurs/{id}` : Détails d'un conducteur
- `GET /api/conducteurs` : Liste paginée des conducteurs
- `PUT /api/conducteurs/{id}` : Modifier un profil conducteur
- `GET /api/conducteurs/recherche?query=...` : Recherche par nom/prénom/email
- `GET /api/conducteurs/{id}/trajets` : Liste des trajets publiés par un conducteur
- `DELETE /api/conducteurs/{id}` : Supprimer un conducteur

#### Passagers :
- `POST /api/passagers` : Créer un passager
- `GET /api/passagers/{id}` : Détails d'un passager
- `GET /api/passagers` : Liste paginée des passagers
- `PUT /api/passagers/{id}` : Modifier un profil passager
- `GET /api/passagers/email/{email}` : Recherche par email
- `GET /api/passagers/{id}/reservations` : Historique des réservations d'un passager
- `DELETE /api/passagers/{id}` : Supprimer un passager

#### Véhicules :
- `POST /api/vehicules` : Ajouter un véhicule (capacité 1 à 8)
- `GET /api/vehicules/{id}` : Détails d'un véhicule
- `GET /api/vehicules/conducteur/{conducteurId}` : Véhicules d'un conducteur
- `PUT /api/vehicules/{id}` : Modifier un véhicule
- `DELETE /api/vehicules/{id}` : Supprimer un véhicule (si non lié à un trajet)

#### Trajets :
- `POST /api/trajets` : Publier un trajet multi-étapes avec ses points d'arrêt
- `GET /api/trajets/{id}` : Consulter le détail d'un trajet (points d'arrêt, places restantes)
- `GET /api/trajets/recherche?villeDepart=...&villeArrivee=...&date=...&prixMax=...` : Rechercher des trajets en requête JPQL unique avec calcul du prix de segment et pagination
- `GET /api/trajets/{id}/reservations?conducteurId=...` : Réservations du trajet (conducteur propriétaire)
- `PATCH /api/trajets/{id}/terminer?conducteurId=...` : Terminer le trajet après son départ
- `DELETE /api/trajets/{id}?conducteurId=...` : Annuler le trajet et ses réservations

#### Réservations :
- `POST /api/reservations` : Réserver des places entre deux points d'arrêt
- `GET /api/reservations/{id}` : Consulter une réservation
- `GET /api/reservations/passager/{passagerId}` : Réservations d'un passager
- `DELETE /api/reservations/{id}?passagerId=...` : Annuler sa réservation (délai >= 24h avant départ)

---

## 🧪 6. Tests Unitaires (JUnit 5 & Mockito)

Lancer tous les tests unitaires :
```bash
./mvnw test -o
```

**32 tests unitaires** sont exécutés sans aucune erreur :
- `ConducteurServiceImplTest` (6 tests) : création, unicité email/permis, recherche, 404.
- `VehiculeServiceImplTest` (6 tests) : création, capacité 1-8, unicité immatriculation, refus transfert propriétaire (403), refus suppression avec trajets (409).
- `TrajetServiceImplTest` (12 tests) : cas nominal, validation capacité (400), véhicule d'un tiers (403), prix départ 0 DH, date future, ordre croissant des passages et prix, ville unique, clôture de trajet (409 avant heure / succès après heure), annulation en bloc trajet + réservations (204).
- `ReservationServiceImplTest` (8 tests) : réservation nominale Salma (201, 50 DH), passage à COMPLET pour Karim (201, 160 DH), rejet trajet complet pour Imane (409), montée après descente (400), doublon réservation confirmée (409), annulation 3 jours avant et retour à PUBLIE (204), rejet annulation 2h avant (409), refus annulation tiers (403).

---

## 📬 7. Collection Postman

Une collection Postman prête à l'emploi est disponible dans le dossier `postman/` :
- Fichier : [`postman/covoiturage_collection.json`](file:///home/vito/Documents/yc-projects/Sprint_3/covoiturage/postman/covoiturage_collection.json)

Elle contient :
- **01 - Conducteurs** (création, consultation, recherche)
- **02 - Passagers** (création, consultation, historique)
- **03 - Véhicules** (création, liste par conducteur, validation capacité)
- **04 - Trajets** (publication Hamid, recherche multi-étapes, réservations conducteur, clôture, annulation)
- **05 - Réservations** (réservation, consultation, annulation)
- **06 - Scénarios de Validation** (l'intégralité des 11 scénarios avec les requêtes exactes du sujet)
