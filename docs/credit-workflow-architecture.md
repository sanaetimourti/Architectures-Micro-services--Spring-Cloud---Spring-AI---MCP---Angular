# E-Bank — architecture du parcours crédit

## Services
- `credit-service` (8084) : API de dépôt, consultation client, décision conseiller et dashboard. Base PostgreSQL indépendante.
- `notification-service` (8085) : consommateur Kafka et API de consultation des notifications du client. Base PostgreSQL indépendante.
- `ai-agent-service` (8090) : serveur Spring AI/MCP existant. Les outils bancaires existants sont dans `BankingMcpTools`.
- `api-gateway` (8880) : point d'entrée Angular via découverte Eureka.
- Keycloak (8080) : realm `ebank`, rôles `CLIENT` et `CONSEILLER`.
- Kafka (9092) : topic `credit.events`, clé = référence de la demande.

## API Credit
- `POST /api/credits` — CLIENT, montant et durée, canal ANGULAR.
- `GET /api/credits/mine` — CLIENT, uniquement le sujet JWT courant.
- `GET /api/credits` — CONSEILLER, filtre `from` / `to` ISO-8601.
- `POST /api/credits/{reference}/decision` — CONSEILLER, ACCEPT ou REJECT et motif obligatoire.
- `GET /api/credits/dashboard` — CONSEILLER, compteurs et délai moyen en heures.

## Événements et notifications
Le service Crédit publie un événement applicatif après la sauvegarde JPA. `CreditEventPublisher` envoie à Kafka avec la phase `AFTER_COMMIT`; la clé Kafka est la référence. Le consommateur Notification stocke l'identifiant d'événement sous contrainte unique afin d'ignorer les rejeux.

## Keycloak de démonstration
Le fichier `infra/keycloak/ebank-realm.json` importe le realm, le client public Angular et deux utilisateurs de démonstration. Changez impérativement les mots de passe avant tout déploiement partagé. Les identifiants de démonstration ne doivent être utilisés qu'en local.

## Démarrage de l'infrastructure
```powershell
docker compose -f docker-compose.credit.yml up -d
```
Les applications Spring utilisent les URL PostgreSQL, Kafka et Keycloak définies dans leurs fichiers `application.yml`. Démarrez ensuite Eureka puis les services Maven.

## Limites à vérifier avant remise
- Configurer Angular avec Keycloak JS et transmettre l'access token aux appels API.
- Ajouter la liaison Telegram authentifiée et le dialogue de confirmation avant l'appel MCP de création.
- Vérifier que le bot Telegram appelle les outils MCP du serveur et non un endpoint de dépôt non authentifié.
- Exécuter `mvn clean verify`, les tests API avec deux clients, le test d'arrêt/redémarrage du consommateur et le rejeu d'un événement.
- Les événements sont envoyés après commit, mais une garantie sans perte entre la base Crédit et Kafka nécessiterait un transactional outbox.
