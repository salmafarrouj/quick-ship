# Quick-Ship — Logistique de colis en microservices

Projet de fin de module (PFM) — **J2EE Avancée**, 5e année IDSI, EMSI — Dr. Salim KHALIL — 2026-2027

**Réalisé par :** Salma Farrouj, Salma Souit, Hiba Tachfine, Douaa Elbaroudi

## Description

Quick-Ship est une plateforme de transport de colis entre entrepôts, construite en architecture microservices avec Spring Boot et Spring Cloud.

Un expéditeur crée un colis, qui est affecté à une tournée datée entre deux villes. Le colis est suivi à chaque étape grâce à un numéro de suivi, puis livré avec preuve. Si un colis est perdu ou retourné, une réclamation client est ouverte automatiquement.

L'unité de traitement est le **colis**, dont le cycle de vie est :

```
EN_ATTENTE → EN_TRANSIT → LIVRE / RETOUR / PERDU
```

> Un colis = 1 expéditeur + 1 destinataire + 1 tournée + 1 numéro de suivi

| Service | Responsabilité | Entités |
|---|---|---|
| `service-reseau` | Dépôts logistiques et lignes de tournée | `Depot`, `Route` |
| `service-expeditions` ⭐ | Expéditions et jalons de suivi (service principal) | `Shipment`, `TrackingEntry` |
| `service-clients` | Comptes expéditeurs et réclamations | `Customer`, `Claim` |

## État d'avancement

| Jalon | Contenu | Tag | État |
|---|---|---|---|
| V1 | CRUD de `Depot`, `Route` (service-reseau) et `Customer` (service-clients) | `v1` | ✅ Terminé |
| V2 | Serveur Eureka, API Gateway en routage dynamique, schéma d'architecture | `v2` | ✅ Terminé |
| V3 | Config Server : configuration centralisée de tous les services | `v3` | ✅ Terminé |
| V4 | service-expeditions, `Claim`, OpenFeign, réservation de capacité | — | ⏳ |
| V5 | service-notification avec RabbitMQ | — | ⏳ |
| V6 | Rate Limiting de la Gateway | — | ⏳ |
| V7 | Réimplémentation événementielle avec Kafka (branche depuis `v3`) | — | ⏳ |

## Diagramme de classes UML global

Chaque bloc correspond à un service métier. Les flèches en pointillés (`---->`) matérialisent les dépendances entre services, sans préjuger du protocole de communication.

```mermaid
classDiagram
    direction LR

    namespace service_reseau {
        class Depot {
            -Long id
            -String nom
            -String ville
            -int capacite
        }
        class Route {
            -Long id
            -String nom
            -String villeDepart
            -String villeArrivee
            -LocalDate dateDepart
            -int dureeEstimee
            -int capaciteColis
        }
    }

    namespace service_expeditions {
        class Shipment {
            -Long id
            -Long customerId
            -String destinataireNom
            -String adresseDestinataire
            -double poids
            -Long routeId
            -BigDecimal montantTransport
            -String numeroSuivi
            -StatutColis statut
        }
        class TrackingEntry {
            -Long id
            -Long shipmentId
            -LocalDateTime date
            -String localisation
            -String commentaire
        }
        class StatutColis {
            <<enumeration>>
            EN_ATTENTE
            EN_TRANSIT
            LIVRE
            RETOUR
            PERDU
        }
    }

    namespace service_clients {
        class Customer {
            -Long id
            -String nom
            -String email
            -BigDecimal encours
            -BigDecimal plafondCredit
            -StatutCustomer statut
        }
        class Claim {
            -Long id
            -Long customerId
            -Long shipmentId
            -String description
            -BigDecimal montant
            -StatutClaim statut
        }
        class StatutCustomer {
            <<enumeration>>
            ACTIF
            SUSPENDU
        }
        class StatutClaim {
            <<enumeration>>
            OUVERTE
            ACCEPTEE
            REJETEE
        }
    }

    %% Relations à l'intérieur des services
    Shipment "1" *-- "0..*" TrackingEntry : jalons
    Shipment --> StatutColis
    Customer "1" -- "0..*" Claim : réclamations
    Customer --> StatutCustomer
    Claim --> StatutClaim

    %% Dépendances entre services (pointillés)
    Shipment ..> Customer : customerId
    Shipment ..> Route : routeId
    Claim ..> Shipment : shipmentId
```

| Dépendance | Raison |
|---|---|
| `Shipment` ⇢ `Customer` | Vérifier le compte expéditeur et son encours avant d'accepter un colis |
| `Shipment` ⇢ `Route` | Vérifier la destination et réserver une unité de capacité sur la tournée datée |
| `Claim` ⇢ `Shipment` | Vérifier le colis concerné par une réclamation |

## Architecture (V3)

Le client n'appelle que la **Gateway** sur le port 8080. Au démarrage, chaque application **récupère sa configuration** auprès du **Config Server**, puis **s'inscrit** auprès d'**Eureka**. La Gateway lit le registre Eureka et crée **automatiquement** une route par service inscrit (routage dynamique).

```mermaid
flowchart TB
    client["Client<br/>(navigateur / PowerShell / Postman)"]

    gateway["API Gateway<br/><b>gateway-service</b><br/>port 8080<br/>Spring Cloud Gateway (WebFlux, Netty)"]
    eureka["Serveur Eureka<br/><b>eureka-server</b><br/>port 8761<br/>registre des services"]
    config["Config Server<br/><b>config-server</b><br/>port 8888<br/>lit le dossier config-repo"]
    repo[("config-repo/<br/>application.properties<br/>service-reseau.properties<br/>service-clients.properties<br/>gateway-service.properties")]

    reseau["<b>service-reseau</b><br/>port 8081<br/>Depot, Route<br/>H2 reseau-db"]
    clients["<b>service-clients</b><br/>port 8082<br/>Customer (Claim en V4)<br/>H2 clients-db"]
    expeditions["<b>service-expeditions</b><br/>port 8083<br/>Shipment, TrackingEntry<br/>(prévu en V4)"]

    client -->|"HTTP :8080"| gateway
    gateway -->|"/service-reseau/**"| reseau
    gateway -->|"/service-clients/**"| clients
    gateway -.->|"/service-expeditions/** (V4)"| expeditions
    gateway -.->|"lecture du registre"| eureka

    reseau -.->|"inscription + heartbeat"| eureka
    clients -.->|"inscription + heartbeat"| eureka
    config -.->|"inscription"| eureka
    expeditions -.->|"inscription (V4)"| eureka

    config --- repo
    gateway -.->|"configuration au démarrage"| config
    reseau -.->|"configuration au démarrage"| config
    clients -.->|"configuration au démarrage"| config

    classDef prevu stroke-dasharray: 5 5,color:#888
    class expeditions prevu
```

| Application | Rôle | Port | État |
|---|---|---|---|
| `gateway-service` | API Gateway, point d'entrée unique, routage dynamique | 8080 | ✅ |
| `eureka-server` | Registre des services (Eureka) | 8761 | ✅ |
| `config-server` | Configuration centralisée (Spring Cloud Config, mode native) | 8888 | ✅ |
| `service-reseau` | Dépôts et tournées | 8081 | ✅ |
| `service-clients` | Expéditeurs (et réclamations en V4) | 8082 | ✅ |
| `service-expeditions` | Colis et suivi | 8083 | V4 |

### Routes de la Gateway

Les routes ne sont pas écrites à la main : elles sont créées à partir des noms inscrits dans Eureka (`spring.application.name`). La Gateway retire le préfixe avant de transmettre la requête.

| Requête reçue par la Gateway | Transmise à |
|---|---|
| `http://localhost:8080/service-reseau/api/depots` | `service-reseau` → `/api/depots` |
| `http://localhost:8080/service-reseau/api/routes` | `service-reseau` → `/api/routes` |
| `http://localhost:8080/service-clients/api/customers` | `service-clients` → `/api/customers` |

## Configuration centralisée (V3)

Toute la configuration des services est rangée dans le dossier **`config-repo/`**, servi par le Config Server :

| Fichier | Contenu |
|---|---|
| `application.properties` | Commun à tous : adresse d'Eureka, réglages JPA, console H2 |
| `service-reseau.properties` | Port 8081, base `reseau-db` |
| `service-clients.properties` | Port 8082, base `clients-db` |
| `gateway-service.properties` | Port 8080, routage dynamique |

Chaque service ne garde en local que **deux lignes** : son nom et l'adresse du Config Server.

```properties
spring.application.name=service-reseau
spring.config.import=configserver:http://localhost:8888
```

La configuration d'un service peut être consultée sur `http://localhost:8888/{nom-du-service}/default`, par exemple http://localhost:8888/service-reseau/default.

## Lancer le projet

Prérequis : JDK 17 ou plus récent. Maven est fourni par le wrapper (`mvnw`).

```powershell
# Compiler tous les modules
.\mvnw clean compile
```

Démarrer les applications **dans cet ordre** (depuis IntelliJ ou avec `.\mvnw -pl <module> spring-boot:run` lancé depuis la racine) :

1. `eureka-server` → tableau de bord : http://localhost:8761
2. `config-server` → les services ne démarrent pas sans lui
3. `service-reseau` et `service-clients` → ils apparaissent dans Eureka
4. `gateway-service` → point d'entrée : http://localhost:8080

Le Config Server doit être lancé **depuis la racine `quick-ship`**, pour trouver le dossier `config-repo`.

Les requêtes de test sont dans les fichiers `http/*.http` de chaque module.

## Technologies

Java 17 · Spring Boot 3.5.6 · Spring Cloud 2025.0.0 (Eureka, Gateway WebFlux, Config) · Spring Data JPA · Hibernate · H2 · Bean Validation · Lombok · Maven