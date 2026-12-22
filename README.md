# 📦 Quick-Ship – Plateforme de logistique de colis en microservices

Projet de fin de module (PFM) – **J2EE Avancée** – EMSI Casablanca, 5e année
Encadrant : **Dr. Salim KHALIL**

**Groupe :** Salma Farrouj · Salma Souit · Hiba Tachfine · Douaa Elbaroudi

Quick-Ship gère le réseau de transport (dépôts, tournées), les comptes clients avec leur crédit, l'expédition et le suivi des colis, les réclamations et la notification des clients par email. L'application est découpée en **microservices Spring Boot / Spring Cloud**, résilients aux pannes.

---

## ✅ État d'avancement

- [x] **V1** – CRUD des microservices métier (Depot, Route, Customer) avec validation et gestion des erreurs
- [x] **V2** – Service Discovery (**Eureka**) et **API Gateway**
- [x] **V3** – Configuration centralisée (**Config Server**)
- [x] **V4** – Communication inter-services (**OpenFeign**) : création de colis avec règles métier transverses, cycle de vie, réclamations automatiques, consultation enrichie
- [x] **V5** – Messagerie asynchrone (**RabbitMQ**) et service de notification par **email**
- [x] **V6** – Résilience (**Resilience4j** : Circuit Breaker, Retry, Timeout, fallbacks) et **idempotence** des créations
- [x] **V7** – Migration de la messagerie **RabbitMQ → Apache Kafka** (mode KRaft), contrats d'événement versionnés, emails de test avec **Mailpit**
- [x] **V8.0** – **Saga chorégraphiée** de création d'un colis : 7 topics, module partagé `contrat-event`, POST en **202**, transitions conditionnelles, réservation unique, **compensation**
- [x] **V8.1** – **Transactional Outbox** (aucun événement perdu si Kafka est arrêté) et **Inbox** (aucun doublon traité)
- [x] **V8.2** – **CQRS** : vue de lecture `colis_vue` maintenue par une projection Kafka, lecture sans Feign, reconstruction par relecture des topics

Chaque version validée est marquée par un **tag Git** (`v1` à `v7`, puis `v8.0`, `v8.1`, `v8.2`).

---

## 🛠️ Stack technique

| Élément | Choix |
|---|---|
| Langage | Java 17 |
| Framework | Spring Boot 3.5.6 |
| Microservices | Spring Cloud 2025.0.0 (Eureka, Gateway, Config, OpenFeign, Circuit Breaker) |
| Résilience | Resilience4j (Circuit Breaker, TimeLimiter) + Retryer Feign |
| Messagerie | **Apache Kafka 3.9** (mode KRaft, sans ZooKeeper) + Spring Kafka, **Kafka UI** — lancés avec **Docker Compose** (RabbitMQ en V5, remplacé en V7) |
| Email | Spring Mail : **Mailpit** en développement (V7), Gmail possible par variables d'environnement |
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

    EXP -- "Feign + Circuit Breaker" --> RES
    EXP -- "Feign + Circuit Breaker" --> CLI
    CLI -- Feign --> EXP
    NOT -- Feign --> CLI

    EXP -- "topic quickship.colis.events" --> K[[Kafka KRaft<br/>9092]]
    CLI -- "topic quickship.reclamations.events" --> K
    K -- "groupe notification-service-group" --> NOT
    NOT -- SMTP --> MAIL[(Mailpit<br/>1025 / 8025)]

    RES --- DB1[(H2 reseau-db)]
    CLI --- DB2[(H2 clients-db)]
    EXP --- DB3[(H2 expeditions-db)]
    NOT --- DB4[(H2 notifications-db)]
```

Tous les services s'inscrivent dans **Eureka** et lisent leur configuration dans le **Config Server**.

| Service | Port | Rôle |
|---|---|---|
| `eureka-server` | 8761 | Annuaire des services (Service Discovery) |
| `config-server` | 8888 | Configuration centralisée (fichiers de `config-repo/`) |
| `gateway-service` | 8080 | Point d'entrée unique, routage dynamique via Eureka |
| `service-reseau` | 8081 | Dépôts et tournées, capacité des tournées |
| `service-clients` | 8082 | Comptes clients, crédit / encours, réclamations |
| `service-expeditions` | 8083 | Colis, tarification, cycle de vie, suivi, résilience |
| `service-notification` | 8084 | Consommation des événements, historique et envoi des emails |
| Kafka (Docker) | 9092 | Broker d'événements, mode KRaft (V7) |
| Kafka UI (Docker) | 8090 | Interface web : topics, messages, groupes de consommateurs |
| Mailpit (Docker) | 1025 / 8025 | Faux serveur SMTP / boîte de réception web |

Chaque service a **sa propre base de données** (*database per service*). Les services communiquent par API REST (synchrone) ou par messages (asynchrone).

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
            String cleIdempotence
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

- **Traits pleins** : relations JPA dans un même service.
- **Pointillés** : références **entre services** par identifiant, récupérées par **OpenFeign**.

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

### Gestion des erreurs

Toutes les erreurs passent par un `@RestControllerAdvice` au format commun :

```json
{ "timestamp": "2026-11-11T15:30:00", "status": 409, "error": "Conflict",
  "message": "La tournée est complète", "path": "/api/routes/1/reservations", "erreursValidation": null }
```

| Code | Cas |
|---|---|
| 400 | Données invalides (Bean Validation) |
| 404 | Ressource introuvable (ici ou dans un autre service) |
| 409 | Règle métier violée, doublon, clé d'idempotence réutilisée |
| 502 | Erreur inattendue d'un service distant |
| 503 | Service distant indisponible, délai dépassé ou **circuit ouvert** |
| 500 | Erreur interne |

---

## V2 – Eureka et API Gateway

- **Eureka** (`http://localhost:8761`) : chaque microservice s'y enregistre sous son nom.
- **API Gateway** (`http://localhost:8080`) : point d'entrée unique, une route par service : `http://localhost:8080/{nom-du-service}/api/...`

---

## V3 – Configuration centralisée (Config Server)

| Fichier de `config-repo/` | Contenu |
|---|---|
| `application.properties` | Commun : Eureka, JPA, H2, adresse de Kafka, noms des topics (V7) |
| `service-reseau.properties` | Port 8081, base `reseau-db` |
| `service-clients.properties` | Port 8082, base `clients-db`, timeouts Feign |
| `service-expeditions.properties` | Port 8083, base, tarifs, timeouts Feign, **circuit breaker + retry** |
| `service-notification.properties` | Port 8084, base, consommateur Kafka (V7), SMTP |
| `gateway-service.properties` | Port 8080, discovery locator |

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
| POST | `/service-clients/api/customers/{id}/verifications` · `/encours` · `/reglements` | Crédit client |
| GET / POST | `/service-expeditions/api/shipments` | Lister / créer un colis |
| GET | `/service-expeditions/api/shipments/{id}` · `/suivi/{numeroSuivi}` | Consulter / suivre |
| POST | `/service-expeditions/api/shipments/{id}/depart` · `/jalons` · `/livraison` · `/retour` · `/perte` | Cycle de vie |
| GET | `/service-expeditions/api/shipments/{id}/details` | **Consultation enrichie** (DTO composé, dégradation gracieuse) |
| GET / POST | `/service-clients/api/claims` | Lister / ouvrir une réclamation |
| POST | `/service-clients/api/claims/{id}/acceptation` · `/rejet` | Décider |

---

## V5 – Messagerie asynchrone (RabbitMQ) et notifications par email

> ℹ️ En **V7**, RabbitMQ a été **remplacé par Kafka** (voir la section V7). Cette section décrit la version V5 (tag `v5`).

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

- Publication **après le commit** (`@TransactionalEventListener(AFTER_COMMIT)`). RabbitMQ arrêté ne bloque pas le métier.
- Files **durables**, retry ×3 (2 s, puis 4 s), puis **Dead Letter Queue**.
- Notifications enregistrées puis envoyées par SMTP : `ENVOYEE`, `ECHEC` (avec la raison) ou `NON_ENVOYEE`.
- **Aucun secret dans Git** : `spring.mail.password=${MAIL_PASSWORD:}`, valeurs données par variables d'environnement au lancement de service-notification (`MAIL_ACTIF`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_REDIRECTION`).

| Méthode | URL | Rôle |
|---|---|---|
| GET | `/service-notification/api/notifications` | Historique (filtre `customerId`) |
| GET | `/service-notification/api/notifications/{id}` | Une notification |

Console RabbitMQ : `http://localhost:15672` (quickship / quickship).

---

## V6 – Résilience (Resilience4j) et idempotence

### Résilience des appels Feign de service-expeditions

Les appels vers **service-reseau** (`RouteClient`) et **service-clients** (`CustomerClient`) sont protégés :

| Mécanisme | Réglage | Effet |
|---|---|---|
| **Timeout** (TimeLimiter) | 4 s | Un appel trop long est abandonné |
| **Retry** (Retryer Feign) | 3 tentatives (500 ms, puis 1 s), **GET uniquement** | Réessaie les erreurs passagères ; une écriture n'est jamais rejouée |
| **Circuit Breaker** | OPEN si ≥ 50 % d'échecs sur les 6 derniers appels (minimum 3), pendant 15 s, puis 2 appels d'essai | Coupe les appels vers un service en panne : réponse **immédiate** |
| **Fallback** (`FallbackFactory`) | Réponse de repli | 503 avec un message clair (« circuit ouvert », « délai dépassé ») |

```mermaid
stateDiagram-v2
    [*] --> CLOSED
    CLOSED --> OPEN : >= 50 % d'échecs
    OPEN --> HALF_OPEN : après 15 s
    HALF_OPEN --> CLOSED : 2 appels d'essai réussis
    HALF_OPEN --> OPEN : échec
```

- Chaque méthode Feign a son propre circuit (ex. `RouteClientfindByIdLong`).
- Les **erreurs métier** (404, 409) **ne comptent pas** comme des pannes : le service a bien répondu.
- Les changements d'état sont journalisés (`Circuit breaker … : CLOSED_TO_OPEN`).
- Démonstration mesurée : service-reseau arrêté, environ **4 000 ms** par appel (timeout), puis le circuit passe **OPEN** et les réponses arrivent en environ **30 ms**. La création de colis répond **503 en 38 ms**. Au redémarrage : **HALF_OPEN**, puis **CLOSED**.

| Méthode | URL | Rôle |
|---|---|---|
| GET | `/service-expeditions/api/resilience/circuits` | État et compteurs de chaque circuit |

### Idempotence de la création de colis

Le client envoie un identifiant unique dans l'en-tête **`Idempotency-Key`** et le garde s'il renvoie la requête.

| Situation | Réponse |
|---|---|
| Nouvelle clé | **201** : colis créé, clé enregistrée (colonne **unique**) |
| Même clé, même demande | **200** + `Idempotent-Replay: true` : même colis renvoyé, **aucune** nouvelle réservation |
| Même clé, autre demande | **409** |
| Requêtes simultanées avec la même clé | La contrainte unique bloque la seconde (**409**), et sa place est libérée (compensation) |
| Pas de clé | **201** : comportement inchangé |

```powershell
curl.exe -X POST http://localhost:8080/service-expeditions/api/shipments `
  -H "Content-Type: application/json" -H "Idempotency-Key: 3f6c1a2e-…" `
  -d '{"customerId":1,"destinataireNom":"Samira","adresseDestinataire":"Avenue Mohammed V, Tanger","poids":2,"routeId":1}'
```

**Limite connue :** si la *réservation* vers service-reseau dépasse le délai alors qu'elle a réussi côté serveur, la place peut rester réservée. C'est pour ça que cette écriture n'est **jamais rejouée** automatiquement. L'étape suivante serait une clé d'idempotence sur `POST /reservations`.

---

## V7 – Migration RabbitMQ → Apache Kafka

```mermaid
flowchart LR
    EXP[service-expeditions<br/>producteur] -- "clé = shipmentId<br/>colis.cree / depart / livre / retour / perte" --> T1[(topic<br/>quickship.colis.events<br/>3 partitions)]
    CLI[service-clients<br/>producteur] -- "clé = claimId<br/>reclamation.ouverte / acceptee / rejetee" --> T2[(topic<br/>quickship.reclamations.events<br/>3 partitions)]
    T1 --> NOT[service-notification<br/>groupe notification-service-group]
    T2 --> NOT
    NOT -- "Feign : nom + email" --> CLI
    NOT -- SMTP --> MAIL[(Mailpit)]
```

**Pourquoi Kafka ?** RabbitMQ supprime un message dès qu'il est consommé. Kafka **conserve** les événements (rétention de 7 jours) : on peut les **relire**, et plusieurs groupes de consommateurs indépendants peuvent lire le même topic. C'est la première brique d'une **architecture orientée événements**. Le projet reste **hybride** : REST / OpenFeign pour les lectures et les décisions immédiates (vérifier un crédit, réserver une place), Kafka pour les traitements différés (les notifications).

### Infrastructure (`docker-compose.yml`)

- **Kafka 3.9 en mode KRaft** : un seul nœud, à la fois broker et contrôleur, sans ZooKeeper.
- **Topics créés à la main** (`KAFKA_AUTO_CREATE_TOPICS_ENABLE=false`) : 3 partitions, facteur de réplication 1 (un seul broker).
- **Kafka UI** sur http://localhost:8090 et **Mailpit** sur http://localhost:8025.

```powershell
docker exec quickship-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --create --topic quickship.colis.events --partitions 3 --replication-factor 1
docker exec quickship-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --create --topic quickship.reclamations.events --partitions 3 --replication-factor 1
```

### Contrat d'événement versionné

Chaque événement (`EvenementColis`, `EvenementReclamation`) contient `eventId` (UUID unique), `eventVersion` (**1**) et `occurredAt` (date UTC ISO-8601), puis les données métier. Le producteur et le consommateur ont **chacun leur propre record Java** avec le même JSON : il n'y a pas de module partagé. Un changement incompatible donnerait une version 2.

### Producteurs (service-expeditions, service-clients)

- `KafkaTemplate.send(topic, clé, événement)`, sérialisation JSON, **après le commit** de la transaction (`@TransactionalEventListener(AFTER_COMMIT)`).
- **Clé = identifiant du colis (ou de la réclamation)** : tous ses événements vont dans **la même partition**, où **l'ordre est garanti** (créé → départ → livré).
- `acks=all` (durabilité), `enable.idempotence=true` (pas de doublon dû au réseau), `max.block.ms=5000` (Kafka arrêté ne bloque pas la requête plus de 5 s).

### Consommateur (service-notification)

- Deux `@KafkaListener` (un par topic) dans le groupe **`notification-service-group`**. Chaque listener indique la classe cible du JSON.
- `enable-auto-commit=false` et `ack-mode=record` : l'offset est validé **après** le traitement de chaque message → sémantique **at least once**.
- `ErrorHandlingDeserializer` : un message au JSON illisible ne bloque pas la partition.
- `DefaultErrorHandler` : **3 essais** espacés de 2 s, puis le message est journalisé et ignoré. Il reste lisible dans le topic.
- Emails envoyés à **Mailpit** (`localhost:1025`) : aucun mot de passe nécessaire. Gmail reste possible avec `MAIL_HOST`, `MAIL_PORT`, `MAIL_AUTH=true`, `MAIL_USERNAME` et `MAIL_PASSWORD`.

### Ce qui a été retiré

`spring-boot-starter-amqp` (3 pom.xml), les 3 `RabbitConfig.java`, les propriétés `spring.rabbitmq.*` de config-repo et le conteneur RabbitMQ.

### Limites connues

- **Publication après le commit, sans Transactional Outbox** : si Kafka est indisponible à cet instant, le colis est enregistré mais l'événement est **perdu**. → **Corrigé en V8.1** (Outbox).
- **At least once** : si le service plante entre l'envoi de l'email et la validation de l'offset, le message est relu et l'email peut partir **deux fois**. → **Corrigé en V8.1** pour les e-mails de la saga (Inbox sur l'`eventId`).
- **Un seul broker** : pas de haute disponibilité. En production : au moins 3 nœuds, `replication-factor=3`, `min.insync.replicas=2`.

---

## V8.0 – Saga chorégraphiée de création d'un colis

Avant la V8, `POST /api/shipments` appelait **en synchrone** service-reseau puis service-clients (Feign). Depuis la V8.0, la création est une **saga chorégraphiée** : aucun chef d'orchestre, chaque service réagit à un **fait** publié dans Kafka et publie le sien.

```mermaid
flowchart LR
    EXP1[service-expeditions<br/>POST → 202<br/>EN_ATTENTE_CLIENT] -- colis.cree --> CLI[service-clients<br/>compte ACTIF ?<br/>crédit suffisant ?]
    CLI -- colis.client.valide --> RES[service-reseau<br/>tournée, date, ville,<br/>place libre ?]
    CLI -- colis.client.refuse --> EXP2[service-expeditions]
    RES -- colis.place.reservee --> EXP2
    RES -- colis.place.refusee --> EXP2
    EXP2 -- "colis.confirme<br/>(CONFIRME)" --> NOT[service-notification<br/>e-mail]
    EXP2 -- "colis.annule<br/>(ANNULE)" --> NOT
    EXP2 -- colis.annule --> RES2[service-reseau<br/>compensation :<br/>place libérée]
```

| Transposition du TP | TP e-commerce | Quick-Ship |
|---|---|---|
| Agrégat | commande | **colis** (service-expeditions) |
| Validation client | clients-service | **service-clients** : compte ACTIF + crédit disponible ≥ montant |
| Réservation | catalogue-service (stock) | **service-reseau** : une **place** sur la tournée (+ tournée existante, pas partie, adresse dans la ville d'arrivée) |
| Statuts | EN_ATTENTE_CLIENT → EN_ATTENTE_STOCK → CONFIRMEE / ANNULEE | **EN_ATTENTE_CLIENT → EN_ATTENTE_PLACE → CONFIRME / ANNULE** (puis EN_TRANSIT → LIVRE / RETOUR / PERDU) |
| Compensation | stock recrédité | **place libérée** |

- **Module partagé `contrat-event`** (Java pur, construit en premier) : l'enveloppe imposée (`eventId`, `eventVersion`, `occurredAt`, `correlationId`, `causationId`), le payload `ColisPayload` enrichi au fil du flux **par copie immuable** (e-mail et nom du client, puis tournée) et les 7 événements, rangés par service producteur.
- **`correlationId` = clé d'idempotence** (`Idempotency-Key`, générée si absente) ; **`causationId`** = `eventId` du message déclencheur (null pour `colis.cree`).
- **POST → `202 Accepted` + `Location`** : la demande est acceptée, le résultat se lit avec `GET /api/shipments/{id}`. Annulation par le client : `POST /api/shipments/{id}/annulation`.
- **Transitions conditionnelles** : `UPDATE ... SET statut = ? WHERE id = ? AND statut IN (...)` ; 0 ligne = message rejoué ou en retard, ignoré.
- **Réservation en une transaction** (place décomptée + ligne `reservations` avec contrainte **UNIQUE** sur `shipment_id`) : un rejeu ne réserve jamais deux places.
- **Compensation idempotente** : sur `colis.annule`, `RESERVEE → LIBEREE` par UPDATE conditionnel, puis la place est rendue une seule fois.
- **Politique d'échec** des consommateurs : 3 tentatives espacées d'1 s, puis log ERROR.
- Clé Kafka = **id du colis** sur les 7 topics (3 partitions chacun). Chaque service a son groupe : `service-clients-saga`, `service-reseau-saga`, `service-expeditions-saga`, `notification-service-group`.

```powershell
foreach($t in "colis.cree","colis.client.valide","colis.client.refuse","colis.place.reservee","colis.place.refusee","colis.confirme","colis.annule"){ docker exec quickship-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --create --if-not-exists --topic $t --partitions 3 --replication-factor 1 }
```

---

## V8.1 – Transactional Outbox et Inbox

- **Outbox** (service-expeditions, service-clients, service-reseau) : table `outbox_event` (`event_id` unique, `cle_partition`, `topic`, `payload` CLOB, `statut` 0/1, `cree_le`, `envoye_le`). L'événement est **sérialisé une fois** et écrit **dans la même transaction** que l'effet métier. Juste après le commit il est envoyé ; à l'accusé de Kafka la ligne passe à 1 dans une transaction séparée.
- **Relais planifié** (toutes les 5 s) : renvoie les lignes restées à 0 depuis plus de 10 s. Kafka arrêté pendant une création → le colis attend, puis la saga reprend seule au retour de Kafka (**test T-reprise**).
- Producteurs : `StringSerializer` (le JSON est déjà prêt), `acks=1`, `enable.idempotence` retiré : la fiabilité vient de l'outbox + inbox.
- **Inbox** (les 4 consommateurs) : table `processed_event` (`event_id` PK, `traite_le`). La garde est la **première instruction** de chaque traitement, **dans la même transaction** que l'effet ; un doublon est ignoré en silence (**test T-inbox** : pas de 2e validation, de 2e réservation ni de 2e e-mail).
- Bases **H2 sur fichier** pour service-clients et service-notification (`data/`, ignoré par Git) : l'inbox survit au redémarrage.

---

## V8.2 – CQRS : vue de lecture et projection

- **`colis_vue`** (service-expeditions) : le modèle de **lecture** d'un colis, avec tout ce qu'affiche l'écran (nom et e-mail du client, tournée, statut, motif). Elle **naît dans la transaction du POST**, puis seule la **projection** la modifie.
- **Projection** `ProjectionColis`, groupe propre **`service-expeditions-projection`** : elle consomme les 5 faits `colis.client.valide`, `colis.client.refuse`, `colis.place.reservee`, `colis.place.refusee`, `colis.annule` (et les faits V7 de départ / livraison / retour / perte). Le **statut cible vient du topic**.
- **Garde d'ordre** : chaque statut a un rang (EN_ATTENTE_CLIENT 0 → … → LIVRE 5) ; un fait de rang inférieur ou égal est ignoré, la vue **ne recule jamais**.
- **Contrat enrichi** : `ColisPayload.nomClient` (ajouté par service-clients) → la vue n'a besoin d'aucun appel.
- `GET /api/shipments/{id}/details`, `/suivi/{numero}/details` et `/vue?customerId=` lisent la vue : **plus de Feign ni de Resilience4j** sur ce chemin, la lecture marche avec service-clients et service-reseau arrêtés.
- **Reconstruction** : `POST /api/shipments/vue/reconstruction` remet les vues à zéro et replace la projection au début des topics (`seekToBeginning`) ; la vue est rebâtie à l'identique.

---

## 🚀 Lancer le projet

Prérequis : **JDK 17+** et **Docker Desktop**.

```powershell
git clone https://github.com/salmafarrouj/quick-ship.git
cd quick-ship
docker compose up -d          # démarre Kafka (KRaft), Kafka UI et Mailpit
# Première fois : créer les 2 topics V7 et les 7 topics V8 (voir les sections V7 et V8.0)
.\mvnw clean compile
```

Démarrer **dans cet ordre** :

1. `config-server` (8888)
2. `eureka-server` (8761)
3. `service-reseau`, `service-clients`, `service-expeditions`, `service-notification`
4. `gateway-service` (8080)

Vérifier sur **http://localhost:8761** que les **6 services** sont **UP**, puis attendre environ **30 à 60 secondes** : la Gateway rafraîchit sa liste depuis Eureka. Après chaque `clean compile`, relancer les services modifiés.

### Consoles H2

| Service | URL | JDBC URL |
|---|---|---|
| reseau | http://localhost:8081/h2-console | `jdbc:h2:mem:reseau-db` |
| clients | http://localhost:8082/h2-console | `jdbc:h2:file:./data/clients-db` (V8.1) |
| expeditions | http://localhost:8083/h2-console | `jdbc:h2:mem:expeditions-db` |
| notification | http://localhost:8084/h2-console | `jdbc:h2:file:./data/notifications-db` (V8.1) |

Utilisateur `sa`, mot de passe vide.

---

## 🧪 Tests automatisés (PowerShell)

| Script | Vérifie | Résultat |
|---|---|---|
| `.\tests\scenario-v4.ps1` | Prépare les données et joue tout le cycle de vie (bases vides) | requêtes en 200 / 201 |
| `.\tests\etape6.ps1` | Réclamations (V4) | 14 OK |
| `.\tests\etape7.ps1` | Consultation enrichie (V4) | 11 OK |
| `.\tests\v5-etape3.ps1` | 13 événements publiés dans RabbitMQ (**tag v5 uniquement**) | 13 / 13 |
| `.\tests\v5-etape4.ps1` | Consommation, files, DLQ, historique (**tag v5 uniquement**) | 11 OK |
| `.\tests\v5-etape5.ps1` | Envoi réel des 13 emails | 4 OK |
| `.\tests\v6-etape1.ps1` | Non-régression avec Resilience4j, erreurs métier ignorées par les circuits | 8 OK |
| `.\tests\v6-etape2.ps1` | Démo interactive du Circuit Breaker (CLOSED, OPEN, HALF_OPEN, CLOSED) | 6 OK |
| `.\tests\v6-etape3.ps1` | Idempotence de la création de colis | 8 OK |
| `.\tests\v7-kafka.ps1` | Kafka de bout en bout : topics, 7 événements consommés, 7 emails dans Mailpit, ordre par partition, contrat versionné, lag = 0 (**tag v7 uniquement**) | 22 OK |
| `.\tests\v8-saga.ps1` | Saga : 202, CONFIRME, client refusé, place refusée, tournée pleine, rejeu, compensation, enveloppe, e-mails | 30 OK |
| `.\tests\v81-outbox.ps1` | Outbox et inbox : doublons ignorés (T-inbox), Kafka arrêté pendant une création (T-reprise) | 14 OK |
| `.\tests\v82-cqrs.ps1` | CQRS : vue née dans le POST, projection, contrat enrichi, garde d'ordre, reconstruction, lecture autonome | 17 OK |

---

## 📁 Structure du projet

```
quick-ship/
├── pom.xml                      # POM parent (multi-modules)
├── docker-compose.yml           # Kafka (KRaft) + Kafka UI + Mailpit
├── config-repo/                 # Configuration centralisée
├── contrat-event/               # V8 : contrat des événements de la saga (Java pur, partagé)
├── eureka-server/
├── config-server/
├── gateway-service/
├── service-reseau/              # Depot, Route
├── service-clients/             # Customer, Claim (+ publication d'événements)
├── service-expeditions/         # Shipment, TrackingEntry (+ événements, résilience, idempotence)
├── service-notification/        # Notification (consommateur Kafka + email)
└── tests/                       # Scripts PowerShell
```