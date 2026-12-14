# JobTrack

Application web de suivi des candidatures de stage et d'emploi (cahier des charges : `docs/Cahier-De-Charge-JobTrack.pdf`).

| Couche | Technologies |
|---|---|
| Frontend | Angular, Angular Material, FullCalendar, Chart.js |
| Backend | Java 17, Spring Boot 4.2, Spring Data JPA, Spring Security (OAuth2 Resource Server), Validation, springdoc |
| Identité | Keycloak 26 (royaume `jobtrack`) |
| Base de données | MySQL 8.4 (H2 en mémoire possible) |

## Démarrage

Prérequis : Java 17+, Node 22+, Docker.

```bash
# 1. MySQL + Keycloak
docker compose up -d
#    port 3306 déjà pris ?  MYSQL_PORT=3307 docker compose up -d   (puis DB_PORT=3307 à l'étape 2)

# 2. API  → http://localhost:8080  (Swagger : /swagger-ui.html)
cd backend && ./mvnw spring-boot:run
#    sans MySQL :  ./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

Le premier démarrage de Keycloak prend ~1 minute. Le royaume est importé depuis `keycloak/realm-jobtrack.json`.

| Accès | Identifiants |
|---|---|
| Compte de démo (application) | `demo@jobtrack.local` / `demo` |
| Console Keycloak — http://localhost:8081 | `admin` / `admin` |

**Base de données et données de démo**
- Le schéma est **recréé à chaque démarrage** de l'API (`spring.jpa.hibernate.ddl-auto=create-drop`) : toutes les données saisies sont perdues à l'arrêt.
- Au démarrage, Liquibase insère ensuite les données du compte de démo : 6 entreprises, 12 candidatures avec leur historique, 6 entretiens. Elles se trouvent dans `backend/src/main/resources/db/changelog/data/001-donnees-demo.sql`.
- Aucun CV ni lettre n'est inséré, car un document a besoin d'un vrai fichier PDF : on l'importe pendant la démo.
- Pour démarrer sans les données de démo : `SEED=false ./mvnw spring-boot:run`.

**Tester l'API avec Postman / curl** : récupérer un jeton puis l'envoyer en `Authorization: Bearer …` (ou via le bouton *Authorize* de Swagger).

```bash
curl -s http://localhost:8081/realms/jobtrack/protocol/openid-connect/token \
  -d grant_type=password -d client_id=jobtrack-frontend \
  -d username=demo@jobtrack.local -d password=demo
```

Tests : `cd backend && ./mvnw test`.

## Architecture

```
Navigateur ──(1) connexion / inscription──▶ Keycloak :8081
    │                                         │ émet un JWT
    └──(2) /api/* + Bearer JWT──▶ Spring Boot :8080 ──▶ MySQL :3306
                                  vérifie le JWT (issuer-uri)
```

- **Keycloak gère les comptes** : inscription, connexion, déconnexion, mot de passe, modification du profil (pages en français). Spring ne stocke aucun mot de passe.
- **Utilisateur local** : au premier appel, créer une ligne `utilisateur` liée au compte Keycloak (`keycloakId` = claim `sub`) et la resynchroniser (nom, prénom, email) à chaque requête.
- **Isolation des données** : toutes les requêtes filtrent par l'utilisateur connecté. Une ressource d'un autre utilisateur renvoie **404**, comme si elle n'existait pas.

### Backend — `backend/src/main/java/com/jobtrack`

Architecture en couches `Controller → Service → Repository`, avec des DTO aux frontières :

```
config/         CORS, Swagger
security/       configuration Spring Security (Resource Server Keycloak)
controllers/    endpoints REST
services/       logique métier et règles de gestion
repositories/   interfaces Spring Data JPA
models/         entités JPA et enums
dto/            objets échangés avec le frontend
exceptions/     gestionnaire global des erreurs et exceptions métier
```

**Conventions**
- Une entité ne sort jamais d'un service : les controllers reçoivent et renvoient des DTO.
- Erreurs : une ressource introuvable renvoie **404** et une règle de gestion violée renvoie **409**. Le gestionnaire global formate toutes les erreurs de la même façon, avec un message en français.
- Les listes sont paginées.
- Le statut d'une candidature ne change que par une seule méthode de service, qui écrit aussi l'historique.

## Répartition

| Membre | Module |
|---|---|
| 1 | Compte, socle (config, security, exceptions), Keycloak |
| 2 | Entreprises, données de démo |
| 3 | Candidatures, statuts, relances |
| 4 | Entretiens, calendrier, charte |
| 5 | CV/lettres, stats, tableau de bord |

Côté backend, chacun ajoute les classes de son module dans les packages de couche (`models/Entreprise.java`, `repositories/EntrepriseRepository.java`, `services/EntrepriseService.java`…).

Branches : `feature/<module>`, fusion dans `main` **chaque soir**.

## Écarts avec le cahier des charges

- **Keycloak remplace** `POST /api/auth/register|login` et BCrypt : l'inscription et la connexion passent par les pages Keycloak, qui hachent elles-mêmes les mots de passe. L'API reste sécurisée par JWT.
- Endpoints ajoutés : `GET /api/candidatures/relances`, ainsi que des filtres `GET /api/entretiens?debut=&fin=` et `GET /api/candidatures?statut=&entrepriseId=&q=`.
- Supprimer un document utilisé le détache des candidatures concernées. Supprimer une candidature supprime aussi ses entretiens et son historique.
- Modèle de données et corrections du diagramme de classes : [`docs/modele-et-flux.md`](docs/modele-et-flux.md).
