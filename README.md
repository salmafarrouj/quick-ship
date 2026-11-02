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

## Architecture

Les cinq applications du PFM : trois services métier, le serveur Eureka et l'API Gateway.

```mermaid
flowchart TB
    client["Client<br/>(navigateur / Postman)"]

    gateway["API Gateway<br/><b>gateway-service</b><br/>port 8080"]
    eureka["Serveur Eureka<br/><b>eureka-server</b><br/>port 8761"]

    reseau["<b>service-reseau</b><br/>port 8081<br/>Depot, Route"]
    clients["<b>service-clients</b><br/>port 8082<br/>Customer, Claim"]
    expeditions["<b>service-expeditions</b><br/>port 8083<br/>Shipment, TrackingEntry"]

    client -->|"HTTP :8080"| gateway
    gateway -->|"route"| reseau
    gateway -->|"route"| clients
    gateway -->|"route"| expeditions
    gateway -.->|"découverte des services"| eureka

    reseau -.->|"inscription"| eureka
    clients -.->|"inscription"| eureka
    expeditions -.->|"inscription"| eureka
```

| Application | Rôle | Port |
|---|---|---|
| `gateway-service` | API Gateway, point d'entrée unique | 8080 |
| `eureka-server` | Registre des services (Eureka) | 8761 |
| `service-reseau` | Dépôts et tournées | 8081 |
| `service-clients` | Expéditeurs et réclamations | 8082 |
| `service-expeditions` | Colis et suivi | 8083 |

Le client n'appelle que la Gateway sur le port 8080. Chaque service métier s'inscrit au démarrage auprès d'Eureka, que la Gateway consulte pour savoir où router chaque requête.

## Technologies

Java 17 · Spring Boot 3.5 · Spring Cloud 2025.0 (Eureka, Gateway) · Spring Data JPA · H2 · Maven