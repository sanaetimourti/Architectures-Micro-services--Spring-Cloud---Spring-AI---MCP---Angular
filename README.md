# E-Bank — Plateforme de demande de crédit multicanale

Application pédagogique de banque construite autour de microservices Spring Boot. Elle permet à un client de déposer une demande de crédit depuis l'interface Angular ou Telegram, puis à un conseiller de consulter les demandes, de prendre une décision motivée et de suivre les notifications.

> **Projet académique — données de démonstration fictives.** Les captures présentées dans le rapport de livrable illustrent les parcours fonctionnels. Les scénarios d'autorisation négative et de reprise/rejeu Kafka restent à compléter par des preuves d'exécution.

## Sommaire

- [Fonctionnalités](#fonctionnalités)
- [Architecture](#architecture)
- [Technologies](#technologies)
- [Parcours fonctionnels](#parcours-fonctionnels)
- [Sécurité et événements](#sécurité-et-événements)
- [Configuration et démarrage](#configuration-et-démarrage)
- [API principales](#api-principales)
- [Tests et état de validation](#tests-et-état-de-validation)
- [Captures et rapport](#captures-et-rapport)
- [Ancienne version du README](#ancienne-version-du-readme)

## Fonctionnalités

### Espace client
- Authentification via Keycloak / OpenID Connect.
- Dépôt d'une demande de crédit depuis Angular.
- Association d'un compte Telegram au compte E-Bank à l'aide d'un code de liaison.
- Consultation de ses demandes et de ses notifications.

### Espace conseiller
- Consultation des demandes de crédit.
- Acceptation ou refus avec un motif obligatoire.
- Tableau de bord avec indicateurs et filtre par période.

### Canaux conversationnels
- Dépôt guidé d'une demande depuis Telegram.
- Confirmation explicite avant l'envoi d'une demande via l'outil MCP.
- Assistant connecté aux outils de consultation du système bancaire.
- Extension de démonstration : suivi des demandes depuis Telegram.

## Architecture

~~~mermaid
flowchart TB
    CLIENT[Client] --> WEB[Angular]
    CLIENT --> TG[Telegram Bot]
    CONSEILLER[Conseiller] --> WEB
    WEB --> KC[Keycloak]
    WEB --> GW[API Gateway]
    TG --> MCP[Bot / MCP]
    MCP --> CREDIT[Credit Service]
    GW --> CREDIT
    GW --> CUSTOMER[Customer Service]
    GW --> EBANK[E-Bank Service]
    CREDIT --> CDB[(Credit DB)]
    CREDIT --> OUTBOX[Outbox événementielle]
    OUTBOX --> KAFKA[(Kafka)]
    KAFKA --> NOTIF[Notification Service]
    NOTIF --> NDB[(Notification DB)]
    DS[Eureka Discovery] -. découverte .-> GW
    DS -. découverte .-> CREDIT
    DS -. découverte .-> NOTIF
    KC -. JWT / rôles .-> GW
~~~

### Services et ports de référence du livrable

| Composant | Port | Responsabilité |
|---|---:|---|
| discovery-service | 8761 | Registre Eureka |
| gateway-service | 9999 | Point d'entrée des API |
| customer-service | 8056 | Gestion des clients |
| ebank-service | 8057 | Gestion des comptes |
| ebank-bot | 8058 | Telegram, Discord et client MCP |
| credit-service | 8059 | Demandes, décisions et outils MCP de crédit |
| notification-service | 8060 | Notifications de décision |
| Keycloak | 8080 | Authentification et rôles |
| Kafka | 9092 | Transport des événements |
| frontend-angular | 4200 | Interfaces client et conseiller |

Les ports indiqués sont ceux du rapport de livrable. Le fichier Compose peut exposer certains services sur d'autres ports selon le profil utilisé.

## Technologies

- **Backend :** Java 21, Spring Boot, Spring Cloud, Spring Security, Spring AI.
- **Architecture :** microservices, Eureka Discovery, API Gateway.
- **Identité :** Keycloak, OpenID Connect, JWT, rôles CLIENT et CONSEILLER.
- **Messagerie :** Apache Kafka.
- **IA et intégration :** MCP, bot Telegram, assistant Discord.
- **Frontend :** Angular.
- **Persistance :** PostgreSQL pour les services de crédit et de notification.

## Parcours fonctionnels

1. Le client s'authentifie via Keycloak.
2. Il dépose une demande depuis Angular ou via Telegram après association du compte.
3. La demande est enregistrée avec le canal d'origine et un statut initial « En attente ».
4. Le conseiller consulte la demande et saisit une décision accompagnée d'un motif.
5. L'événement de décision est publié vers Kafka et consommé par le service de notification.
6. Le client consulte le statut et la notification dans son espace ou via Telegram.

## Sécurité et événements

- Authentification centralisée avec Keycloak.
- Contrôle des rôles côté serveur : CLIENT et CONSEILLER.
- Les clients ne doivent accéder qu'à leurs propres demandes et notifications.
- Les décisions du conseiller exigent un motif.
- Le dépôt Telegram via MCP demande une confirmation explicite.
- Le rapport décrit une outbox pour publier les événements et une déduplication par identifiant d'événement côté consommateur.

**À démontrer avant de considérer la validation complète :** refus d'accès entre deux clients, refus d'accès aux fonctions conseiller pour un CLIENT, redémarrage du consommateur et rejeu Kafka sans notification en double.

## Configuration et démarrage

Le démarrage dépend des fichiers Compose et des profils présents dans le dépôt. Pour lancer l'environnement de démonstration avec Docker Compose, depuis la racine :

~~~powershell
docker compose -f docker-compose.credit.yml up -d
docker compose -f docker-compose.credit.yml ps
~~~

Consulter les journaux d'un service :

~~~powershell
docker compose -f docker-compose.credit.yml logs --tail=100 credit-service
docker compose -f docker-compose.credit.yml logs --tail=100 notification-service
docker compose -f docker-compose.credit.yml logs --tail=100 kafka
~~~

Ne jamais committer les secrets. Configurer les variables d'environnement nécessaires (par exemple les jetons du bot Telegram, le secret interne entre services et la clé API du fournisseur LLM) dans un fichier local non versionné ou dans les secrets de l'environnement d'exécution.

Pour la compilation backend lorsque Java 21 et Maven sont disponibles :

~~~powershell
mvn --batch-mode --no-transfer-progress clean verify
~~~

## API principales

Les routes suivantes sont celles du parcours crédit documenté :

| Méthode | Route | Rôle | Description |
|---|---|---|---|
| POST | /api/credits | CLIENT | Déposer une demande |
| GET | /api/credits/mine | CLIENT | Consulter ses demandes |
| GET | /api/credits | CONSEILLER | Consulter les demandes |
| POST | /api/credits/{reference}/decision | CONSEILLER | Décider avec un motif |
| GET | /api/credits/dashboard | CONSEILLER | Indicateurs du tableau de bord |
| GET | /api/notifications/mine | CLIENT | Consulter ses notifications |
| POST | /api/credits/telegram/link-code | CLIENT | Générer un code de liaison Telegram |

Les routes internes de liaison Telegram ne sont pas destinées à être appelées directement depuis le navigateur.

## Tests et état de validation

- **Backend Maven :** un workflow GitHub Actions a terminé avec succès le job Maven sur le commit 60c25d59. [Consulter l'exécution GitHub Actions](https://github.com/sanaetimourti/Architectures-Micro-services--Spring-Cloud---Spring-AI---MCP---Angular/actions/runs/51758942774).
- **Tests unitaires ajoutés :** tests du cycle de vie et des décisions de crédit, ainsi que de la déduplication des événements de notification.
- **Tests Angular / Docker / Keycloak / Kafka / Telegram de bout en bout :** ne pas les considérer comme validés sur la seule base du build Maven ; ils doivent être exécutés et documentés dans un environnement complet.
- **Preuves restantes :** le rapport actuel identifie explicitement l'absence de captures pour le refus d'accès par rôle/client et pour l'arrêt/redémarrage et le rejeu Kafka.

## Captures et rapport

Le rapport de livrable contient les captures d'écran de démonstration suivantes :

| Page du rapport | Contenu |
|---:|---|
| 3 | Services enregistrés dans Eureka et exemples Swagger |
| 4 | Connexion Keycloak et espace client |
| 5–6 | Dépôt via Telegram, vue des deux canaux et annulation |
| 7 | Tableau de bord conseiller et décision |
| 8 | Notification de décision |
| 9–10 | Suivi Telegram et assistant Discord |

Les captures sont issues du rapport fourni pour ce projet ; elles illustrent l'interface et les parcours documentés, et ne remplacent pas les preuves de tests manquantes signalées ci-dessus.

## Ancienne version du README

L'ancienne présentation du dépôt a été conservée sans modification dans [README-ancienne-version.md](README-ancienne-version.md).
