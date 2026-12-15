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

Le premier démarrage de Keycloak prend ~1 minute. Le royaume est importé depuis `keycloak/realm-jobtrack.json`, **uniquement s'il n'existe pas encore**. Après une modification de ce fichier (nouveau client, thème…), il faut repartir d'une base vide : `docker compose down -v && docker compose up -d` (efface aussi les comptes créés).

| Accès | Identifiants |
|---|---|
| Étudiant de démo (12 candidatures) | `demo@jobtrack.local` / `demo` |
| Autres étudiants | `binta.sow@jobtrack.local`, `ousmane.ba@jobtrack.local` / `demo` |
| Super admin (API `/api/admin/**` uniquement) | `admin@jobtrack.local` / `admin` |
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

## Connexion et inscription

L'API redirige vers les pages Keycloak, aux couleurs de JobTrack (thème `keycloak/themes/jobtrack`). Le mot de passe est saisi sur Keycloak : ni l'API ni Angular ne le voient.

| Endpoint | Rôle |
|---|---|
| `GET /api/auth/login` | Redirige vers la page de connexion |
| `GET /api/auth/register` | Redirige vers la page d'inscription |
| `GET /api/auth/callback` | Retour de Keycloak (appelé par Keycloak, pas par le frontend) |
| `POST /api/auth/refresh` | Corps `{ "refreshToken": "…" }` → nouveaux jetons |
| `GET /api/auth/logout?idToken=…` | Ferme la session Keycloak et revient sur `http://localhost:4200/` |

**Côté Angular** (déjà branché)
- `ng serve` redirige `/api/**` vers `http://localhost:8080` (`frontend/proxy.conf.json`) : le frontend appelle toujours des URL relatives (`/api/...`).
- Les liens « Se connecter » / « Créer un compte » de l'accueil et la page `/connexion` mènent à `/api/auth/login` et `/api/auth/register` par une navigation complète, pas par `HttpClient`.
- La page `auth/callback` lit les jetons dans le fragment (`#accessToken=…`), les retire aussitôt de l'URL, les garde dans `sessionStorage`, charge `GET /api/utilisateurs/moi`, puis ouvre le tableau de bord. En cas d'échec ou d'annulation, elle renvoie vers `/connexion?erreur=<message>`, qui affiche le message.
- `core/auth.interceptor.ts` ajoute `Authorization: Bearer …` à chaque appel `/api/**`. Il rafraîchit le jeton (15 min) avant son expiration, ou après un 401, et rejoue la requête.
- La session survit à un rechargement de page, pas à la fermeture de l'onglet. « Se déconnecter » ferme aussi la session Keycloak.
- Seuls l'utilisateur et la connexion viennent de l'API. Les candidatures, entreprises, etc. restent sur les données de démo (`core/services/README.md`).

Le thème se modifie dans `keycloak/themes/jobtrack/login` : `resources/css/jobtrack.css` pour le style, `messages/messages_fr.properties` pour les textes. En `start-dev`, il suffit de recharger la page Keycloak.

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
- **Rôles** : stockés en base (`utilisateur.role`), lus à chaque requête par `security/RolesDepuisBase`, vérifiés par `@PreAuthorize` sur chaque endpoint (refus : **403** JSON). Les comptes et leur rôle sont créés par le seed Liquibase (`db/changelog/data/002-comptes-et-roles.sql`) ; un compte créé par l'inscription Keycloak devient `ETUDIANT`.

| Rôle | Endpoints |
|---|---|
| `ETUDIANT` | `/api/entreprises`, `/api/candidatures`, `/api/documents`, `/api/entretiens`, `/api/statistiques` (ses propres données) |
| `SUPER_ADMIN` | `GET /api/admin/etudiants?q=&page=&size=&sort=` (liste + nombre de candidatures), `GET /api/admin/etudiants/{id}` (fiche + statistiques), `GET /api/admin/statistiques` (chiffres de la plateforme). Lecture seule ; pas d'accès aux endpoints étudiant. |
| Les deux | `GET /api/utilisateurs/moi` (profil + `role`) |
| Public | `/api/auth/**`, Swagger |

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

- **Keycloak remplace** `POST /api/auth/register|login` et BCrypt : `GET /api/auth/login` et `/register` redirigent vers les pages Keycloak (thème JobTrack), qui hachent elles-mêmes les mots de passe. L'API reste sécurisée par JWT.
- **Rôle super admin** (absent du cahier des charges) : consultation des étudiants et statistiques globales, voir *Rôles* ci-dessus. Dans Angular, le super admin arrive sur `/admin` (vue d'ensemble, liste et fiche des étudiants) ; l'espace étudiant lui est fermé, et inversement.
- Endpoints ajoutés : `GET /api/candidatures/relances`, ainsi que des filtres `GET /api/entretiens?debut=&fin=` et `GET /api/candidatures?statut=&entrepriseId=&q=`.
- Supprimer un document utilisé le détache des candidatures concernées. Supprimer une candidature supprime aussi ses entretiens et son historique.
- Modèle de données et corrections du diagramme de classes : [`docs/modele-et-flux.md`](docs/modele-et-flux.md).
