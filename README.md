# 📦 Quick-Ship – Plateforme de logistique de colis en microservices

Projet de fin de module (PFM) – **J2EE Avancée** – EMSI Casablanca, 5e année
Encadrant : **Dr. Salim KHALIL**

**Groupe :** Salma Farrouj · Salma Souit · Hiba Tachfine · Douaa Elbaroudi

Quick-Ship gère le réseau de transport (dépôts, tournées), les comptes clients avec leur crédit, l'expédition et le suivi des colis, ainsi que les réclamations. L'application est découpée en **microservices Spring Boot / Spring Cloud**.

---

## ✅ État d'avancement

- [x] **V1** – CRUD des microservices métier (Depot, Route, Customer) avec validation et gestion des erreurs
- [x] **V2** – Service Discovery (**Eureka**) et **API Gateway**
- [x] **V3** – Configuration centralisée (**Config Server**)
- [x] **V4** – Communication inter-services (**OpenFeign**) : création de colis avec règles métier transverses, cycle de vie, réclamations automatiques, consultation enrichie
- [ ] **V5** – Messagerie asynchrone (RabbitMQ) et service de notification par email
- [ ] **V6** – Résilience (Circuit Breaker, Retry, Timeout) et idempotence
- [ ] **V7** – Variante Kafka (branche `v7-kafka`)

Chaque version validée est marquée par un **tag Git** (`v1`, `v2`, `v3`, `v4`).

---

## 🛠️ Stack technique

| Élément | Choix |
|---|---|
| Langage | Java 17 |
| Framework | Spring Boot 3.5.6 |
| Microservices | Spring Cloud 2025.0.0 (Eureka, Gateway, Config, OpenFeign) |
| Persistance | Spring Data JPA / Hibernate, base **H2 en mémoire** (une base par service) |
| Validation | Bean Validation (`@NotBlank`, `@Positive`, `@AssertTrue`…) |
| Outils | Maven multi-modules (`mvnw`), Lombok, IntelliJ IDEA, Git / GitHub |

---

## 🏗️ Architecture

```mermaid
flowchart TB
    U[Client / Navigateur / PowerShell] --> GW[API Gateway<br/>8080]

    subgraph Infrastructure
        EU[Eureka Server<br/>8761]
        CS[Config Server<br/>8888]
        REPO[(config-repo/)]
        CS --> REPO
    end

    GW --> RES[service-reseau<br/>8081]
    GW --> CLI[service-clients<br/>8082]
    GW --> EXP[service-expeditions<br/>8083]

    EXP -- Feign --> RES
    EXP -- Feign --> CLI
    CLI -- Feign --> EXP

    RES --- DB1[(H2 reseau-db)]
    CLI --- DB2[(H2 clients-db)]
    EXP --- DB3[(H2 expeditions-db)]

    RES -. s'enregistre .-> EU
    CLI -. s'enregistre .-> EU
    EXP -. s'enregistre .-> EU
    GW -. découvre .-> EU

    RES -. lit sa config .-> CS
    CLI -. lit sa config .-> CS
    EXP -. lit sa config .-> CS
    GW -. lit sa config .-> CS
```

### Les services et leurs ports

| Service | Port | Rôle |
|---|---|---|
| `eureka-server` | 8761 | Annuaire des services (Service Discovery) |
| `config-server` | 8888 | Configuration centralisée (fichiers de `config-repo/`) |
| `gateway-service` | 8080 | Point d'entrée unique, routage dynamique via Eureka |
| `service-reseau` | 8081 | Dépôts et tournées, capacité des tournées |
| `service-clients` | 8082 | Comptes clients, crédit / encours, réclamations |
| `service-expeditions` | 8083 | Colis, tarification, cycle de vie, suivi |

Chaque service a **sa propre base de données** (principe *database per service*). Les services ne partagent jamais de table : ils communiquent uniquement par API REST.

---

## 📐 Modèle de données (UML)

```mermaid
classDiagram
    direction LR

    namespace service_reseau {
        class Depot {
            Long id
            String nom
            String ville
            String adresse
        }
        class Route {
            Long id
            String nom
            String villeDepart
            String villeArrivee
            LocalDate dateDepart
            int dureeEstimee
            int capaciteColis
            int colisReserves
            getPlacesDisponibles() int
        }
    }

    namespace service_clients {
        class Customer {
            Long id
            String nom
            String email
            BigDecimal encours
            BigDecimal plafondCredit
            StatutCustomer statut
        }
        class Claim {
            Long id
            Long shipmentId
            String description
            BigDecimal montant
            StatutClaim statut
            LocalDateTime dateOuverture
        }
    }

    namespace service_expeditions {
        class Shipment {
            Long id
            String numeroSuivi
            Long customerId
            Long routeId
            String destinataireNom
            String adresseDestinataire
            double poids
            BigDecimal montantTransport
            StatutColis statut
        }
        class TrackingEntry {
            Long id
            LocalDateTime date
            String localisation
            String commentaire
        }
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
    class StatutColis {
        <<enumeration>>
        EN_ATTENTE
        EN_TRANSIT
        LIVRE
        RETOUR
        PERDU
    }

    Customer "1" --> "*" Claim : réclamations
    Shipment "1" *-- "*" TrackingEntry : jalons
    Shipment ..> Customer : customerId (Feign)
    Shipment ..> Route : routeId (Feign)
    Claim ..> Shipment : shipmentId (Feign)
    Customer --> StatutCustomer
    Claim --> StatutClaim
    Shipment --> StatutColis
```

- **Traits pleins** : relations JPA dans un même service (même base).
- **Pointillés** : références **entre services**, sous forme d'identifiant (`customerId`, `routeId`, `shipmentId`). On n'utilise pas de clé étrangère : la donnée est récupérée par appel **OpenFeign**.

---

## V1 – CRUD des microservices métier

### Endpoints (accès direct ou via la Gateway)

| Service | Méthode | URL | Rôle |
|---|---|---|---|
| reseau | GET / POST | `/api/depots` | Lister / créer un dépôt |
| reseau | GET / PUT / DELETE | `/api/depots/{id}` | Lire / modifier / supprimer |
| reseau | GET / POST | `/api/routes` | Lister (avec recherche) / créer une tournée |
| reseau | GET / PUT / DELETE | `/api/routes/{id}` | Lire / modifier / supprimer |
| clients | GET / POST | `/api/customers` | Lister / créer un client |
| clients | GET / PUT / DELETE | `/api/customers/{id}` | Lire / modifier / supprimer |

### Règles de validation principales

- Une tournée doit avoir une **ville de départ différente** de la ville d'arrivée (`@AssertTrue`).
- La capacité d'une tournée est **strictement positive**.
- L'email d'un client est **unique**, et il est normalisé en minuscules.
- Le plafond de crédit est positif. L'encours démarre à 0.

### Gestion des erreurs

Toutes les erreurs passent par un `@RestControllerAdvice` (`GlobalExceptionHandler`) qui renvoie toujours le même format JSON :

```json
{
  "timestamp": "2026-11-11T15:30:00",
  "status": 409,
  "error": "Conflict",
  "message": "La tournée est complète",
  "path": "/api/routes/1/reservations",
  "erreursValidation": null
}
```

| Code | Cas |
|---|---|
| 400 | Données invalides (Bean Validation) : le détail est dans `erreursValidation` |
| 404 | Ressource introuvable (`ResourceNotFoundException`) |
| 409 | Règle métier violée (`BusinessException`) ou doublon |
| 502 | Erreur inattendue d'un service distant |
| 503 | Service distant indisponible |
| 500 | Erreur interne |

---

## V2 – Eureka et API Gateway

- **Eureka Server** (`http://localhost:8761`) : chaque microservice s'y enregistre au démarrage sous son nom (`service-reseau`, `service-clients`…). Pour un retrait rapide des services arrêtés, l'auto-préservation est désactivée et l'éviction se fait toutes les 5 s.
- **API Gateway** (`http://localhost:8080`) : c'est le point d'entrée unique. Le *discovery locator* crée automatiquement une route par service enregistré :

```
http://localhost:8080/{nom-du-service}/api/...
ex. http://localhost:8080/service-clients/api/customers
```

La Gateway ne connaît **aucune adresse en dur**. Elle demande à Eureka où se trouve chaque service, avec répartition de charge si plusieurs instances tournent.

---

## V3 – Configuration centralisée (Config Server)

Le **Config Server** (`http://localhost:8888`, mode `native`) sert les fichiers du dossier `config-repo/` :

| Fichier | Contenu |
|---|---|
| `application.properties` | Commun à tous : URL Eureka, JPA, console H2 |
| `service-reseau.properties` | Port 8081, base `reseau-db` |
| `service-clients.properties` | Port 8082, base `clients-db`, timeouts Feign |
| `service-expeditions.properties` | Port 8083, base `expeditions-db`, **tarifs**, timeouts Feign |
| `gateway-service.properties` | Port 8080, discovery locator |

Chaque service ne garde en local que son nom et l'adresse du Config Server :

```properties
spring.application.name=service-clients
spring.config.import=configserver:http://localhost:8888
```

Pour vérifier la configuration servie : `http://localhost:8888/service-expeditions/default`

---

## V4 – Communication inter-services (OpenFeign)

### Appels entre services

```mermaid
flowchart LR
    EXP[service-expeditions<br/>8083]
    CLI[service-clients<br/>8082]
    RES[service-reseau<br/>8081]

    EXP -- "GET route, réserver / libérer une place" --> RES
    EXP -- "GET client, vérifier crédit, augmenter encours" --> CLI
    EXP -- "ouvrir / lister les réclamations" --> CLI
    CLI -- "GET colis (vérifier RETOUR / PERDU)" --> EXP
```

Les appels passent par **OpenFeign** et utilisent le **nom Eureka** du service, jamais une adresse en dur. Les erreurs distantes sont traduites par un `FeignErrorDecoder` : 404 → 404, 409 → 409, service arrêté → 503. Les timeouts sont fixés dans `config-repo` (connexion 2 s, lecture 5 s).

### Création d'un colis : règles métier transverses

| Ordre | Vérification | Service appelé | Erreur |
|---|---|---|---|
| 1 | La tournée existe | service-reseau | 404 |
| 2 | L'adresse du destinataire est dans la ville d'arrivée | local | 409 |
| 3 | Calcul du tarif : `20 + poids × 5` (configurable dans config-repo) | local | – |
| 4 | Le client est ACTIF et son crédit couvre le montant | service-clients | 409 |
| 5 | Réservation d'une place (UPDATE atomique : pas de surréservation) | service-reseau | 409 si complète ou partie |
| 6 | Enregistrement du colis. **En cas d'échec, la place est libérée (compensation)** | local | – |

Le colis reçoit un numéro de suivi unique au format `QS-2026-XXXXXXXX`.

### Cycle de vie du colis

```mermaid
stateDiagram-v2
    [*] --> EN_ATTENTE
    EN_ATTENTE --> EN_TRANSIT : départ
    EN_TRANSIT --> EN_TRANSIT : jalon
    EN_TRANSIT --> LIVRE : livraison (encours du client augmenté)
    EN_TRANSIT --> RETOUR : retour (réclamation ouverte)
    EN_TRANSIT --> PERDU : perte (réclamation ouverte)
    LIVRE --> [*]
    RETOUR --> [*]
    PERDU --> [*]
```

- Les transitions autorisées sont définies **dans l'enum** `StatutColis` (`peutPasserA`). Toute transition interdite renvoie **409**.
- Un colis terminé (livré, retourné, perdu) **libère sa place** sur la tournée.
- En cas de retour ou de perte, une **réclamation est ouverte automatiquement** après la validation de la transaction (`@TransactionalEventListener(AFTER_COMMIT)`). On n'accepte qu'**une seule réclamation par colis**. Son montant est égal au montant du transport.

### Endpoints ajoutés en V4 (via la Gateway `http://localhost:8080`)

| Méthode | URL | Rôle |
|---|---|---|
| POST | `/service-reseau/api/routes/{id}/reservations` | Réserver une place |
| DELETE | `/service-reseau/api/routes/{id}/reservations` | Libérer une place |
| POST | `/service-clients/api/customers/{id}/verifications` | Vérifier statut + crédit |
| POST | `/service-clients/api/customers/{id}/encours` | Augmenter l'encours |
| POST | `/service-clients/api/customers/{id}/reglements` | Enregistrer un règlement |
| GET / POST | `/service-expeditions/api/shipments` | Lister (filtres `customerId`, `statut`) / créer un colis |
| GET | `/service-expeditions/api/shipments/{id}` | Un colis + ses jalons |
| GET | `/service-expeditions/api/shipments/suivi/{numeroSuivi}` | Suivi par numéro |
| POST | `/service-expeditions/api/shipments/{id}/depart` | EN_ATTENTE → EN_TRANSIT |
| POST | `/service-expeditions/api/shipments/{id}/jalons` | Ajouter un jalon de suivi |
| POST | `/service-expeditions/api/shipments/{id}/livraison` | → LIVRE |
| POST | `/service-expeditions/api/shipments/{id}/retour` | → RETOUR + réclamation |
| POST | `/service-expeditions/api/shipments/{id}/perte` | → PERDU + réclamation |
| GET | `/service-expeditions/api/shipments/{id}/details` | **Consultation enrichie** (DTO composé) |
| GET | `/service-expeditions/api/shipments/suivi/{numeroSuivi}/details` | Idem, par numéro de suivi |
| GET / POST | `/service-clients/api/claims` | Lister (filtres) / ouvrir une réclamation |
| GET | `/service-clients/api/claims/{id}` | Une réclamation |
| POST | `/service-clients/api/claims/{id}/acceptation` | Accepter |
| POST | `/service-clients/api/claims/{id}/rejet` | Rejeter |

### Consultation enrichie et dégradation gracieuse

`GET /api/shipments/{id}/details` rassemble en **un seul JSON** :
- le colis et ses jalons (base locale) ;
- l'expéditeur (service-clients) ;
- la tournée (service-reseau) ;
- les réclamations (service-clients).

Si un service est arrêté, la partie correspondante vaut `null`, et le champ `avertissements` explique ce qui manque. On ne renvoie pas d'erreur 503 pour toute la réponse.

```json
"tournee": null,
"avertissements": ["Impossible de récupérer la tournée (service-reseau) : Connect timed out ..."]
```

---

## 🚀 Lancer le projet

Prérequis : **JDK 17+**. Maven n'est pas nécessaire, grâce au wrapper `mvnw`.

```powershell
git clone https://github.com/salmafarrouj/quick-ship.git
cd quick-ship
.\mvnw clean compile
```

Démarrer les services **dans cet ordre**, en attendant chaque fois que le précédent soit prêt :

1. `config-server` (8888) : il doit démarrer en premier, puisque les autres y lisent leur configuration
2. `eureka-server` (8761)
3. `service-reseau` (8081), `service-clients` (8082), `service-expeditions` (8083)
4. `gateway-service` (8080)

Vérifier dans **http://localhost:8761** que les 4 services (3 métiers + Gateway) apparaissent avec le statut **UP**.

### Consoles H2

| Service | URL | JDBC URL |
|---|---|---|
| reseau | http://localhost:8081/h2-console | `jdbc:h2:mem:reseau-db` |
| clients | http://localhost:8082/h2-console | `jdbc:h2:mem:clients-db` |
| expeditions | http://localhost:8083/h2-console | `jdbc:h2:mem:expeditions-db` |

Utilisateur `sa`, mot de passe vide.

---

## 🧪 Tests

### Fichiers `.http` (IntelliJ)

- `service-reseau/http/depots.http`, `service-reseau/http/routes.http`
- `service-clients/http/customers.http`
- `gateway-service/http/gateway.http`

### Scripts PowerShell automatisés (V4)

À lancer sur des bases **vides** : redémarrer service-reseau, service-clients et service-expeditions, puis :

```powershell
.\tests\scenario-v4.ps1   # crée tournée, client, 3 colis et joue tout le cycle de vie
.\tests\etape6.ps1        # réclamations : 14 vérifications
.\tests\etape7.ps1        # consultation enrichie : 11 vérifications
```

Chaque script affiche `OK` / `KO` pour chaque vérification, puis un bilan final.

---

## 📁 Structure du projet

```
quick-ship/
├── pom.xml                      # POM parent (multi-modules)
├── config-repo/                 # Configuration centralisée (lue par config-server)
├── eureka-server/
├── config-server/
├── gateway-service/
├── service-reseau/              # Depot, Route
├── service-clients/             # Customer, Claim
├── service-expeditions/         # Shipment, TrackingEntry
└── tests/                       # Scripts PowerShell de tests
```

Organisation interne de chaque microservice métier :

```
com.quickship.<service>/
├── entity/        # Entités JPA et enums
├── repository/    # Spring Data JPA
├── dto/           # Records d'entrée / sortie
├── service/       # Logique métier
├── controller/    # API REST
├── client/        # Clients OpenFeign (V4)
├── event/         # Événements internes (V4)
└── exception/     # Exceptions + GlobalExceptionHandler
```