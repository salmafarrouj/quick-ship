# 📦 Quick-Ship – Plateforme de logistique de colis en microservices

Projet de fin de module (PFM) – **J2EE Avancée** – EMSI Casablanca, 5e année
Encadrant : **Dr. Salim KHALIL**

**Groupe :** Salma Farrouj · Salma Souit · Hiba Tachfine · Douaa Elbaroudi

Quick-Ship gère le réseau de transport (dépôts, tournées), les comptes clients avec leur crédit, l'expédition et le suivi des colis, les réclamations et la notification des clients par email. L'application est découpée en **microservices Spring Boot / Spring Cloud**.

---

## ✅ État d'avancement

- [x] **V1** – CRUD des microservices métier (Depot, Route, Customer) avec validation et gestion des erreurs
- [x] **V2** – Service Discovery (**Eureka**) et **API Gateway**
- [x] **V3** – Configuration centralisée (**Config Server**)
- [x] **V4** – Communication inter-services (**OpenFeign**) : création de colis avec règles métier transverses, cycle de vie, réclamations automatiques, consultation enrichie
- [x] **V5** – Messagerie asynchrone (**RabbitMQ**) et service de notification par **email**
- [ ] **V6** – Résilience (Circuit Breaker, Retry, Timeout) et idempotence

Chaque version validée est marquée par un **tag Git** (`v1` à `v5`).

---

## 🛠️ Stack technique

| Élément | Choix |
|---|---|
| Langage | Java 17 |
| Framework | Spring Boot 3.5.6 |
| Microservices | Spring Cloud 2025.0.0 (Eureka, Gateway, Config, OpenFeign) |
| Messagerie | RabbitMQ 3.13 (Spring AMQP), lancé avec **Docker Compose** |
| Email | Spring Mail (SMTP Gmail) |
| Persistance | Spring Data JPA / Hibernate, base **H2 en mémoire** (une base par service) |
| Validation | Bean Validation (`@NotBlank`, `@Positive`, `@AssertTrue`…) |
| Outils | Maven multi-modules (`mvnw`), Lombok, Docker, IntelliJ IDEA, Git / GitHub |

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
    GW --> NOT[service-notification<br/>8084]

    EXP -- Feign --> RES
    EXP -- Feign --> CLI
    CLI -- Feign --> EXP
    NOT -- Feign --> CLI

    EXP -- événements colis --> MQ[[RabbitMQ<br/>5672 / 15672]]
    CLI -- événements réclamations --> MQ
    MQ -- files --> NOT
    NOT -- SMTP --> MAIL[(Gmail)]

    RES --- DB1[(H2 reseau-db)]
    CLI --- DB2[(H2 clients-db)]
    EXP --- DB3[(H2 expeditions-db)]
    NOT --- DB4[(H2 notifications-db)]
```

Tous les services s'inscrivent dans **Eureka** et lisent leur configuration dans le **Config Server**.

### Les services et leurs ports

| Service | Port | Rôle |
|---|---|---|
| `eureka-server` | 8761 | Annuaire des services (Service Discovery) |
| `config-server` | 8888 | Configuration centralisée (fichiers de `config-repo/`) |
| `gateway-service` | 8080 | Point d'entrée unique, routage dynamique via Eureka |
| `service-reseau` | 8081 | Dépôts et tournées, capacité des tournées |
| `service-clients` | 8082 | Comptes clients, crédit / encours, réclamations |
| `service-expeditions` | 8083 | Colis, tarification, cycle de vie, suivi |
| `service-notification` | 8084 | Consommation des événements, historique et envoi des emails |
| RabbitMQ (Docker) | 5672 / 15672 | Courtier de messages / console web |

Chaque service a **sa propre base de données** (principe *database per service*). Les services ne partagent jamais de table : ils communiquent par API REST (synchrone) ou par messages (asynchrone).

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

    namespace service_notification {
        class Notification {
            Long id
            String typeEvenement
            String reference
            Long customerId
            String destinataireEmail
            String sujet
            String message
            StatutEnvoi statutEnvoi
            LocalDateTime dateCreation
            LocalDateTime dateEnvoi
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
    class StatutEnvoi {
        <<enumeration>>
        NON_ENVOYEE
        ENVOYEE
        ECHEC
    }

    Customer "1" --> "*" Claim : réclamations
    Shipment "1" *-- "*" TrackingEntry : jalons
    Shipment ..> Customer : customerId (Feign)
    Shipment ..> Route : routeId (Feign)
    Claim ..> Shipment : shipmentId (Feign)
    Notification ..> Customer : customerId (Feign)
    Customer --> StatutCustomer
    Claim --> StatutClaim
    Shipment --> StatutColis
    Notification --> StatutEnvoi
```

- **Traits pleins** : relations JPA dans un même service (même base).
- **Pointillés** : références **entre services**, sous forme d'identifiant. On n'utilise pas de clé étrangère : la donnée est récupérée par **OpenFeign**.

---

## V1 – CRUD des microservices métier

| Service | Méthode | URL | Rôle |
|---|---|---|---|
| reseau | GET / POST | `/api/depots` | Lister / créer un dépôt |
| reseau | GET / PUT / DELETE | `/api/depots/{id}` | Lire / modifier / supprimer |
| reseau | GET / POST | `/api/routes` | Lister (avec recherche) / créer une tournée |
| reseau | GET / PUT / DELETE | `/api/routes/{id}` | Lire / modifier / supprimer |
| clients | GET / POST | `/api/customers` | Lister / créer un client |
| clients | GET / PUT / DELETE | `/api/customers/{id}` | Lire / modifier / supprimer |

Règles principales :
- ville de départ différente de la ville d'arrivée ;
- capacité strictement positive ;
- email client unique, normalisé en minuscules.

### Gestion des erreurs

Toutes les erreurs passent par un `@RestControllerAdvice`, qui renvoie toujours le même format :

```json
{ "timestamp": "2026-11-11T15:30:00", "status": 409, "error": "Conflict",
  "message": "La tournée est complète", "path": "/api/routes/1/reservations", "erreursValidation": null }
```

| Code | Cas |
|---|---|
| 400 | Données invalides (Bean Validation) |
| 404 | Ressource introuvable |
| 409 | Règle métier violée ou doublon |
| 502 | Erreur inattendue d'un service distant |
| 503 | Service distant indisponible |
| 500 | Erreur interne |

---

## V2 – Eureka et API Gateway

- **Eureka** (`http://localhost:8761`) : chaque microservice s'y enregistre sous son nom.
- **API Gateway** (`http://localhost:8080`) : point d'entrée unique. Le *discovery locator* crée une route par service : `http://localhost:8080/{nom-du-service}/api/...`

---

## V3 – Configuration centralisée (Config Server)

Le **Config Server** (`http://localhost:8888`, mode `native`) sert les fichiers de `config-repo/` :

| Fichier | Contenu |
|---|---|
| `application.properties` | Commun : Eureka, JPA, H2, **connexion RabbitMQ**, nom de l'exchange |
| `service-reseau.properties` | Port 8081, base `reseau-db` |
| `service-clients.properties` | Port 8082, base `clients-db`, timeouts Feign |
| `service-expeditions.properties` | Port 8083, base `expeditions-db`, tarifs, timeouts Feign |
| `service-notification.properties` | Port 8084, base `notifications-db`, retry RabbitMQ, SMTP |
| `gateway-service.properties` | Port 8080, discovery locator |

Chaque service ne garde en local que `spring.application.name` et `spring.config.import=configserver:http://localhost:8888`.

---

## V4 – Communication inter-services (OpenFeign)

### Création d'un colis : règles métier transverses

| Ordre | Vérification | Service appelé | Erreur |
|---|---|---|---|
| 1 | La tournée existe | service-reseau | 404 |
| 2 | L'adresse est dans la ville d'arrivée | local | 409 |
| 3 | Tarif : `20 + poids × 5` (config-repo) | local | – |
| 4 | Client ACTIF et crédit suffisant | service-clients | 409 |
| 5 | Réservation d'une place (UPDATE atomique) | service-reseau | 409 |
| 6 | Enregistrement. **En cas d'échec, la place est libérée (compensation)** | local | – |

### Cycle de vie du colis

```mermaid
stateDiagram-v2
    [*] --> EN_ATTENTE
    EN_ATTENTE --> EN_TRANSIT : départ
    EN_TRANSIT --> EN_TRANSIT : jalon
    EN_TRANSIT --> LIVRE : livraison (encours augmenté)
    EN_TRANSIT --> RETOUR : retour (réclamation ouverte)
    EN_TRANSIT --> PERDU : perte (réclamation ouverte)
    LIVRE --> [*]
    RETOUR --> [*]
    PERDU --> [*]
```

### Endpoints ajoutés en V4 (via la Gateway)

| Méthode | URL | Rôle |
|---|---|---|
| POST / DELETE | `/service-reseau/api/routes/{id}/reservations` | Réserver / libérer une place |
| POST | `/service-clients/api/customers/{id}/verifications` | Vérifier statut + crédit |
| POST | `/service-clients/api/customers/{id}/encours` | Augmenter l'encours |
| POST | `/service-clients/api/customers/{id}/reglements` | Enregistrer un règlement |
| GET / POST | `/service-expeditions/api/shipments` | Lister / créer un colis |
| GET | `/service-expeditions/api/shipments/{id}` | Un colis + ses jalons |
| GET | `/service-expeditions/api/shipments/suivi/{numeroSuivi}` | Suivi par numéro |
| POST | `/service-expeditions/api/shipments/{id}/depart` · `/jalons` · `/livraison` · `/retour` · `/perte` | Cycle de vie |
| GET | `/service-expeditions/api/shipments/{id}/details` | **Consultation enrichie** (DTO composé) |
| GET / POST | `/service-clients/api/claims` | Lister / ouvrir une réclamation |
| POST | `/service-clients/api/claims/{id}/acceptation` · `/rejet` | Décider |

La **consultation enrichie** assemble le colis, l'expéditeur, la tournée et les réclamations. Si un service est arrêté, la partie manquante vaut `null` et le champ `avertissements` l'explique (**dégradation gracieuse**).

---

## V5 – Messagerie asynchrone (RabbitMQ) et notifications par email

### Principe

```mermaid
flowchart LR
    EXP[service-expeditions] -- "colis.cree / depart / livre / retour / perte" --> EX{{Exchange<br/>quickship.events<br/>type topic}}
    CLI[service-clients] -- "reclamation.ouverte / acceptee / rejetee" --> EX
    EX -- "colis.*" --> Q1[(notification.colis)]
    EX -- "reclamation.*" --> Q2[(notification.reclamations)]
    Q1 --> NOT[service-notification]
    Q2 --> NOT
    NOT -- "après 3 échecs" --> DLQ[(notification.dlq)]
    NOT -- "Feign : nom + email" --> CLI
    NOT -- SMTP --> MAIL[(Gmail)]
```

- **Producteurs** : service-expeditions et service-clients publient leurs événements **après le commit** (`@TransactionalEventListener(AFTER_COMMIT)`). Si RabbitMQ est arrêté, le métier n'est pas bloqué.
- **Exchange `topic`** : le producteur envoie avec une *routing key* (`colis.livre`…). Le **consommateur** déclare ses files et ses abonnements (`colis.*`, `reclamation.*`).
- **Messages JSON** autonomes : ils contiennent tout le nécessaire (numéro de suivi, client, statut, motif).
- **Fiabilité** : files **durables**. Si service-notification est arrêté, les messages attendent et sont traités au redémarrage. En cas d'erreur, Spring réessaie **3 fois** (2 s, puis 4 s), puis range le message dans la **Dead Letter Queue** `notification.dlq`.
- **Email** : chaque notification est enregistrée (historique), puis envoyée par SMTP. Statut : `ENVOYEE`, `ECHEC` (avec la raison) ou `NON_ENVOYEE` (envoi désactivé).

### Endpoints ajoutés en V5

| Méthode | URL | Rôle |
|---|---|---|
| GET | `/service-notification/api/notifications` | Historique (filtre `customerId`), les plus récentes d'abord |
| GET | `/service-notification/api/notifications/{id}` | Une notification |

### Configuration de l'email (aucun secret dans Git)

Le mot de passe n'est **jamais** dans le code ni dans `config-repo` : `spring.mail.password=${MAIL_PASSWORD:}`. Les valeurs sont données au lancement de service-notification par **variables d'environnement** (dans IntelliJ : *Edit Configurations*, puis *Environment variables*) :

```
MAIL_ACTIF=true;MAIL_HOST=smtp.gmail.com;MAIL_PORT=587;MAIL_AUTH=true;MAIL_STARTTLS=true;
MAIL_USERNAME=<adresse gmail>;MAIL_PASSWORD=<mot de passe d'application Gmail>;
MAIL_FROM=<adresse gmail>;MAIL_REDIRECTION=<adresse de test>
```

`MAIL_REDIRECTION` (mode démonstration) envoie tous les emails vers une adresse de test, en indiquant le vrai destinataire en tête du message. Les clients de test ont en effet de fausses adresses.

### Console RabbitMQ

`http://localhost:15672` (quickship / quickship) : exchange `quickship.events`, files `notification.colis`, `notification.reclamations` et `notification.dlq`.

---

## 🚀 Lancer le projet

Prérequis : **JDK 17+** et **Docker Desktop**.

```powershell
git clone https://github.com/salmafarrouj/quick-ship.git
cd quick-ship
docker compose up -d          # démarre RabbitMQ
.\mvnw clean compile
```

Démarrer **dans cet ordre** :

1. `config-server` (8888)
2. `eureka-server` (8761)
3. `service-reseau`, `service-clients`, `service-expeditions`, `service-notification` (avec les variables email)
4. `gateway-service` (8080)

Vérifier sur **http://localhost:8761** que les **6 services** sont **UP**, puis attendre environ 30 secondes, le temps que la Gateway rafraîchisse sa liste.

### Consoles H2

| Service | URL | JDBC URL |
|---|---|---|
| reseau | http://localhost:8081/h2-console | `jdbc:h2:mem:reseau-db` |
| clients | http://localhost:8082/h2-console | `jdbc:h2:mem:clients-db` |
| expeditions | http://localhost:8083/h2-console | `jdbc:h2:mem:expeditions-db` |
| notification | http://localhost:8084/h2-console | `jdbc:h2:mem:notifications-db` |

Utilisateur `sa`, mot de passe vide.

---

## 🧪 Tests automatisés (PowerShell)

À lancer sur des bases **vides** : redémarrer reseau, clients, expeditions (et notification), puis :

| Script | Vérifie | Résultat |
|---|---|---|
| `.\tests\scenario-v4.ps1` | Prépare les données et joue tout le cycle de vie | toutes les requêtes en 200 / 201 |
| `.\tests\etape6.ps1` | Réclamations (V4) | 14 OK |
| `.\tests\etape7.ps1` | Consultation enrichie (V4) | 11 OK |
| `.\tests\v5-etape3.ps1` | Les 13 événements publiés dans RabbitMQ | 13 / 13 |
| `.\tests\v5-etape4.ps1` | Consommation, files, DLQ, historique | 11 OK |
| `.\tests\v5-etape5.ps1` | Envoi réel des 13 emails | 4 OK |

Fichiers `.http` (IntelliJ) : `service-reseau/http/`, `service-clients/http/`, `gateway-service/http/`.

---

## 📁 Structure du projet

```
quick-ship/
├── pom.xml                      # POM parent (multi-modules)
├── docker-compose.yml           # RabbitMQ
├── config-repo/                 # Configuration centralisée
├── eureka-server/
├── config-server/
├── gateway-service/
├── service-reseau/              # Depot, Route
├── service-clients/             # Customer, Claim (+ publication d'événements)
├── service-expeditions/         # Shipment, TrackingEntry (+ publication d'événements)
├── service-notification/        # Notification (consommateur RabbitMQ + email)
└── tests/                       # Scripts PowerShell
```