# E-Bank — Architecture microservices, Spring Cloud, Spring AI et MCP

Plateforme bancaire pédagogique construite avec **Spring Boot, Spring Cloud, Spring AI/MCP et Angular**. Le dépôt rassemble le socle microservices (clients, comptes, découverte, configuration, gateway et assistant IA) ainsi que le parcours E-Bank de **demande de crédit multicanale**, avec un espace client, un espace conseiller, Telegram, Keycloak, Kafka et les notifications.

> **Projet académique — données de démonstration fictives.** Les captures ci-dessous proviennent du rapport de livrable. Elles illustrent les parcours présentés, mais ne remplacent pas les preuves de tests d'intégration manquantes indiquées dans la section Validation.

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Architecture](#architecture)
- [Technologies et services](#technologies-et-services)
- [Parcours de crédit](#parcours-de-crédit)
- [Sécurité et événements](#sécurité-et-événements)
- [Démarrage](#démarrage)
- [API principales](#api-principales)
- [Assistant IA et MCP](#assistant-ia-et-mcp)
- [Validation](#validation)
- [Captures du rapport](#captures-du-rapport)

## Fonctionnalités

### Socle microservices
- Gestion des clients et des comptes bancaires.
- Découverte de services avec Eureka et routage via API Gateway.
- Configuration centralisée avec Config Server.
- Communication interservices avec OpenFeign et résilience avec Resilience4j.
- Assistant conversationnel Spring AI et intégration MCP.

### Parcours E-Bank crédit
- Dépôt d'une demande depuis l'interface Angular ou via Telegram.
- Association du compte Telegram à l'identité E-Bank avec un code de liaison.
- Confirmation explicite avant la création d'une demande depuis le canal Telegram/MCP.
- Consultation des demandes et des notifications par le client.
- Consultation, décision motivée (acceptation ou refus) et tableau de bord filtré par période pour le conseiller.

## Architecture

```mermaid
flowchart TB
  CLIENT[Client] --> WEB[Angular]
  ADVISOR[Conseiller] --> WEB
  WEB --> KC[Keycloak / OIDC]
  WEB --> GW[API Gateway]
  GW --> CUSTOMER[Customer Service]
  GW --> BANK[E-Bank Service]
  GW --> CREDIT[Credit Service]
  CLIENT --> TG[Telegram]
  TG --> BOT[Bot / Spring AI / MCP]
  BOT --> CREDIT
  BOT --> AI[AI Agent]
  CREDIT --> CDB[(PostgreSQL crédit)]
  CREDIT --> KAFKA[(Kafka credit.events)]
  KAFKA --> NOTIF[Notification Service]
  NOTIF --> NDB[(PostgreSQL notifications)]
  DISC[Eureka Discovery] -. découverte .-> GW
  DISC -. découverte .-> CREDIT
  DISC -. découverte .-> NOTIF
  CFG[Config Server] -. configuration .-> GW
  CFG -. configuration .-> CUSTOMER
  CFG -. configuration .-> BANK
```

## Technologies et services

| Composant | Port de référence | Rôle |
|---|---:|---|
| discovery-service (Eureka) | 8761 | Registre de découverte |
| config-server | 8888 | Configuration centralisée |
| custumer-service | 8082 | API et données clients |
| e-bank-service | 8083 | Comptes bancaires, OpenFeign et Resilience4j |
| api-gateway | 8880 | Routage vers les microservices |
| ai-agent-service | 8090 | Assistant Spring AI et outils MCP |
| credit-service | 8084 | Demandes de crédit et décisions |
| notification-service | 8085 | Consommation Kafka et notifications |
| Keycloak | 8080 | Authentification, rôles et JWT |
| Kafka | 9092 | Événements de crédit |
| frontend-angular | 4200 | Interfaces web client/conseiller |

Les ports 5433 et 5434 exposent respectivement les bases PostgreSQL de crédit et de notification définies dans `docker-compose.credit.yml`. Les ports de service sont ceux déclarés dans les configurations applicatives ; un autre profil ou une configuration de gateway peut modifier les ports exposés.

## Parcours de crédit

1. Le client se connecte avec Keycloak.
2. Il dépose une demande depuis Angular, ou associe d'abord son compte Telegram puis utilise le parcours conversationnel.
3. Le dépôt Telegram/MCP nécessite une confirmation explicite.
4. Le conseiller consulte les demandes, filtre les résultats et prend une décision avec un motif.
5. Le service de notification consomme les événements Kafka et enregistre les notifications.
6. Le client consulte ses demandes et ses notifications.

## Sécurité et événements

- Authentification OAuth2 / OpenID Connect avec Keycloak et validation des JWT côté services.
- Rôles applicatifs `CLIENT` et `CONSEILLER`, contrôlés côté serveur.
- Les routes « mine » limitent les demandes et notifications à l'identité du client authentifié.
- Une décision conseiller exige un motif.
- Le dépôt Telegram via MCP est soumis à une confirmation explicite.
- Le consommateur de notification vérifie l'identifiant de l'événement et la base possède une contrainte d'unicité pour limiter les doublons.

**Point de vigilance :** la publication après validation en base ne constitue pas à elle seule une garantie transactionnelle de livraison. Le scénario de reprise/rejeu Kafka et la validation complète des accès doivent être exécutés et documentés avant de revendiquer une validation de bout en bout.

## Démarrage

### Prérequis
- Java 21
- Maven 3.9+
- Node.js et npm
- Docker Desktop avec Docker Compose
- Une clé API LLM si l'assistant IA est activé
- Variables/secrets du bot Telegram ou du webhook Discord si ces intégrations sont utilisées

### Démarrer les dépendances E-Bank crédit

Depuis la racine du dépôt, dans PowerShell :

```powershell
docker compose -f docker-compose.credit.yml up -d
docker compose -f docker-compose.credit.yml ps
```

Le fichier Compose démarre PostgreSQL pour le crédit et les notifications, Kafka et Keycloak. Les microservices applicatifs doivent ensuite être lancés selon leur configuration et leur profil.

Consulter les journaux :

```powershell
docker compose -f docker-compose.credit.yml logs --tail=100 kafka
docker compose -f docker-compose.credit.yml logs --tail=100 keycloak
```

### Compiler le backend

```powershell
mvn --batch-mode --no-transfer-progress clean verify
```

### Démarrer les services du socle

Depuis la racine du projet, lancer les services nécessaires dans des terminaux distincts :

```powershell
mvn -pl discovery-service spring-boot:run
mvn -pl config-server spring-boot:run
mvn -pl custumer-service spring-boot:run
mvn -pl e-bank-service spring-boot:run
mvn -pl api-gateway spring-boot:run
```

Pour l'agent IA :

```powershell
$env:OPENAI_API_KEY = "VOTRE_CLE_API"
mvn -pl ai-agent-service spring-boot:run
```

Pour Angular :

```powershell
cd frontend-angular
npm install
npm start
```

Ne jamais committer de clés API, mots de passe, jetons Telegram/Discord ou secrets internes. Utiliser des variables d'environnement ou un fichier local non versionné.

## API principales

| Méthode | Route | Rôle | Description |
|---|---|---|---|
| POST | `/api/credits` | CLIENT | Déposer une demande |
| GET | `/api/credits/mine` | CLIENT | Consulter ses demandes |
| GET | `/api/credits` | CONSEILLER | Consulter les demandes |
| POST | `/api/credits/{reference}/decision` | CONSEILLER | Décider avec un motif |
| GET | `/api/credits/dashboard` | CONSEILLER | Indicateurs du tableau de bord |
| GET | `/api/notifications/mine` | CLIENT | Consulter ses notifications |
| POST | `/api/credits/telegram/link-code` | CLIENT | Générer un code de liaison Telegram |

Les endpoints des services historiques (clients, comptes, chatbot et notifications Telegram/Discord) restent disponibles dans leurs modules respectifs.

## Assistant IA et MCP

Le module `ai-agent-service` utilise Spring AI pour exposer des outils de consultation du système bancaire. Le parcours de crédit ajoute une intégration MCP/Telegram avec génération d'un code de liaison et confirmation explicite avant soumission. Les appels externes nécessitent les variables d'environnement et services correspondants.

## Validation

- **Backend Maven :** un workflow GitHub Actions a terminé avec succès le job Maven sur le commit `60c25d59`. [Consulter l'exécution GitHub Actions](https://github.com/sanaetimourti/Architectures-Micro-services--Spring-Cloud---Spring-AI---MCP---Angular/actions/runs/51758942774).
- **Tests unitaires :** tests ajoutés pour le service de crédit et la déduplication du consommateur de notifications.
- **Non démontré par ce build seul :** tests Angular dans un navigateur, intégration Docker/Keycloak/Kafka/Telegram de bout en bout, refus d'accès entre deux clients, refus des opérations conseiller pour un CLIENT, arrêt/redémarrage du consommateur et rejeu Kafka sans doublon.
- Les captures du rapport prouvent l'existence des écrans/parcours présentés, pas les scénarios d'autorisation négative ou de reprise qui ne disposent pas encore de preuve dédiée.

## Captures du rapport

Les 21 captures ci-dessous sont extraites du rapport de livrable. Chaque figure est affichée séparément à une largeur confortable ; cliquez sur une image pour l’ouvrir à sa résolution complète.

### Figure 1 — Services enregistrés dans Eureka

[![Figure 1 — Services enregistrés dans Eureka](docs/screenshots/figure-01.jpg)](docs/screenshots/figure-01.jpg)

### Figure 2 — API des clients dans Swagger

[![Figure 2 — API des clients dans Swagger](docs/screenshots/figure-02.jpg)](docs/screenshots/figure-02.jpg)

### Figure 3 — API des comptes dans Swagger

[![Figure 3 — API des comptes dans Swagger](docs/screenshots/figure-03.jpg)](docs/screenshots/figure-03.jpg)

### Figure 4 — Compte enrichi avec les données du client

[![Figure 4 — Compte enrichi avec les données du client](docs/screenshots/figure-04.jpg)](docs/screenshots/figure-04.jpg)

### Figure 5 — Page de connexion Keycloak

[![Figure 5 — Page de connexion Keycloak](docs/screenshots/figure-05.jpg)](docs/screenshots/figure-05.jpg)

### Figure 6 — Espace client sans demande

[![Figure 6 — Espace client sans demande](docs/screenshots/figure-06.jpg)](docs/screenshots/figure-06.jpg)

### Figure 7 — Demande de 5 000 MAD sur 24 mois déposée depuis Angular

[![Figure 7 — Demande de 5 000 MAD sur 24 mois déposée depuis Angular](docs/screenshots/figure-07.jpg)](docs/screenshots/figure-07.jpg)

### Figure 8 — Récapitulatif avant confirmation Telegram

[![Figure 8 — Récapitulatif avant confirmation Telegram](docs/screenshots/figure-08.jpg)](docs/screenshots/figure-08.jpg)

### Figure 9 — Les deux canaux dans l’espace client

[![Figure 9 — Les deux canaux dans l’espace client](docs/screenshots/figure-09.jpg)](docs/screenshots/figure-09.jpg)

### Figure 10 — Annulation sans nouveau dépôt

[![Figure 10 — Annulation sans nouveau dépôt](docs/screenshots/figure-10.jpg)](docs/screenshots/figure-10.jpg)

### Figure 11 — Deux demandes en attente dans le tableau de bord conseiller

[![Figure 11 — Deux demandes en attente dans le tableau de bord conseiller](docs/screenshots/figure-11.jpg)](docs/screenshots/figure-11.jpg)

### Figure 12 — Demande Telegram acceptée

[![Figure 12 — Demande Telegram acceptée](docs/screenshots/figure-12.jpg)](docs/screenshots/figure-12.jpg)

### Figure 13 — Indicateurs filtrés par période

[![Figure 13 — Indicateurs filtrés par période](docs/screenshots/figure-13.jpg)](docs/screenshots/figure-13.jpg)

### Figure 14 — Notification de décision

[![Figure 14 — Notification de décision](docs/screenshots/figure-14.jpg)](docs/screenshots/figure-14.jpg)

### Figure 15 — Une seule notification affichée

[![Figure 15 — Une seule notification affichée](docs/screenshots/figure-15.jpg)](docs/screenshots/figure-15.jpg)

### Figure 16 — Suivi des demandes depuis Telegram

[![Figure 16 — Suivi des demandes depuis Telegram](docs/screenshots/figure-16.jpg)](docs/screenshots/figure-16.jpg)

### Figure 17 — Liste des clients par le chatbot

[![Figure 17 — Liste des clients par le chatbot](docs/screenshots/figure-17.jpg)](docs/screenshots/figure-17.jpg)

### Figure 18 — Liste des comptes par le chatbot

[![Figure 18 — Liste des comptes par le chatbot](docs/screenshots/figure-18.jpg)](docs/screenshots/figure-18.jpg)

### Figure 19 — Ajout de l’application au serveur Discord

[![Figure 19 — Ajout de l’application au serveur Discord](docs/screenshots/figure-19.jpg)](docs/screenshots/figure-19.jpg)

### Figure 20 — Premier échange sur Discord

[![Figure 20 — Premier échange sur Discord](docs/screenshots/figure-20.jpg)](docs/screenshots/figure-20.jpg)

### Figure 21 — Clients obtenus par appel d’outil

[![Figure 21 — Clients obtenus par appel d’outil](docs/screenshots/figure-21.jpg)](docs/screenshots/figure-21.jpg)
