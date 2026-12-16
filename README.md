# JobTrack

Application web de suivi des candidatures de stage et d'emploi (cahier des charges : `docs/Cahier-De-Charge-JobTrack.pdf`).

| Couche | Technologies |
|---|---|
| Frontend | Angular, Angular Material, FullCalendar, Chart.js |
| Backend | Java 17, Spring Boot 4.2, Spring Data JPA, Spring Security (OAuth2 Resource Server), Validation, springdoc |
| Identité | Keycloak 26 (royaume `jobtrack`) |
| Base de données | MySQL 8.4 (H2 en mémoire possible) |

## Démarrage

Prérequis : Docker (Java 17+ et Node 22.22+/24 seulement pour développer hors conteneur).

```bash
cp .env.example .env                  # puis y mettre les identifiants SMTP Mailtrap
docker compose up -d --build
```

Tout est en HTTP, sans proxy : chaque service a son port.

| Adresse | Service |
|---|---|
| http://localhost:4200/ | Frontend Angular (build servi par nginx) |
| http://localhost:8080/api/… — Swagger : http://localhost:8080/swagger-ui.html | API Spring Boot |
| http://localhost:8081/ — console : http://localhost:8081/admin | Keycloak |
| localhost:3306 (`MYSQL_PORT` dans `.env` si le port est pris) | MySQL, pour l'IDE |

Le premier démarrage prend 1 à 2 minutes (construction des images, puis Keycloak). Le royaume est importé depuis `keycloak/realm-jobtrack.json`, **uniquement s'il n'existe pas encore**. Après une modification de ce fichier, il faut repartir d'une base vide : `docker compose down -v && docker compose up -d` (efface aussi les comptes créés). Après une modification du code : `docker compose up -d --build backend` (ou `frontend`).

| Accès | Identifiants |
|---|---|
| Étudiant de démo (12 candidatures) | `demo@jobtrack.local` / `demo` |
| Autres étudiants | `binta.sow@jobtrack.local`, `ousmane.ba@jobtrack.local` / `demo` |
| Super admin (API `/api/admin/**` uniquement) | `admin@jobtrack.local` / `admin` |
| Console Keycloak — http://localhost:8081/admin | `admin` / `admin` |

**Base de données et données de démo**
- Le schéma est **recréé à chaque démarrage** de l'API (`spring.jpa.hibernate.ddl-auto=create-drop`) : toutes les données saisies sont perdues à l'arrêt.
- Au démarrage, Liquibase insère ensuite les données du compte de démo : 6 entreprises, 12 candidatures avec leur historique, 6 entretiens. Elles se trouvent dans `backend/src/main/resources/db/changelog/data/001-donnees-demo.sql`.
- Aucun CV ni lettre n'est inséré, car un document a besoin d'un vrai fichier PDF : on l'importe pendant la démo.
- Pour démarrer sans les données de démo : `SEED=false` dans `.env`.

**Tester l'API avec Postman / curl** : récupérer un jeton puis l'envoyer en `Authorization: Bearer …` (ou via le bouton *Authorize* de Swagger).

```bash
curl -s http://localhost:8081/realms/jobtrack/protocol/openid-connect/token \
  -d grant_type=password -d client_id=jobtrack-frontend \
  -d username=demo@jobtrack.local -d password=demo
```

Tests : `cd backend && ./mvnw test`.

## Docker Compose : réglages, développement

Tout se règle dans `.env` (modèle commenté : `.env.example`). Services : `frontend` (build Angular servi par nginx), `backend`, `keycloak`, `mysql`. Volumes : `mysql-data`, `uploads` (PDF). Ports modifiables : `FRONTEND_PORT`, `BACKEND_PORT`, `KEYCLOAK_PORT`, `MYSQL_PORT`.

**Adresses.** Il n'y a pas de proxy : le navigateur parle à chaque service sur son port.
- Le frontend appelle l'API directement sur http://localhost:8080/api. Cette adresse n'est pas compilée dans le build : le conteneur l'écrit au démarrage dans `config.js` (variable `API_URL`), lue par `src/app/core/api.ts`. L'API autorise l'origine du frontend en CORS (`FRONTEND_URL`).
- Keycloak est vu par le navigateur sur http://localhost:8081 (`KC_HOSTNAME`), adresse qui sert aussi d'émetteur des jetons. Dans le réseau Docker, l'API joint Keycloak en `http://keycloak:8080` (`KEYCLOAK_INTERNAL_URL`) : elle vérifie l'émetteur sur l'adresse publique et lit les clés sur l'adresse interne.
- Après connexion, Keycloak revient sur http://localhost:8080/api/auth/callback, puis l'API renvoie vers le frontend.

**Développer une partie hors Docker** (débogueur, rechargement à chaud) : arrêter le conteneur, puis lancer le processus sur le même port.
```bash
# API dans l'IDE ou en ligne de commande, sur 8080
docker compose stop backend
cd backend && set -a && . ../.env && set +a && SPRING_PROFILES_ACTIVE=dev DB_PORT=${MYSQL_PORT:-3306} ./mvnw spring-boot:run
# Frontend en ng serve, sur 4200 (appelle /api, redirigé vers localhost:8080 par proxy.conf.json)
docker compose stop frontend
cd frontend && npm start
```

Cette branche n'a pas de HTTPS : tout circule en clair, ce qui suffit sur une machine de développement. Pour une mise en ligne, voir la branche `main` (proxy Caddy et HTTPS de l'API).

## Connexion et inscription

L'API redirige vers les pages Keycloak, aux couleurs de JobTrack (thème `keycloak/themes/jobtrack`). Le mot de passe est saisi sur Keycloak : ni l'API ni Angular ne le voient.

| Endpoint | Rôle |
|---|---|
| `GET /api/auth/login` | Redirige vers la page de connexion |
| `GET /api/auth/register` | Redirige vers la page d'inscription |
| `GET /api/auth/callback` | Retour de Keycloak (appelé par Keycloak, pas par le frontend) |
| `POST /api/auth/refresh` | Corps `{ "refreshToken": "…" }` → nouveaux jetons |
| `GET /api/auth/logout?idToken=…` | Ferme la session Keycloak et revient sur la page d'accueil du frontend (`FRONTEND_URL`) |

**Côté Angular** (déjà branché)
- Toutes les adresses de l'API partent de la constante `API` (`core/api.ts`), lue dans `config.js` : `http://localhost:8080/api` dans le conteneur (appel direct, CORS) ; `/api` avec `npm start`, que `ng serve` redirige vers `http://localhost:8080` (`frontend/proxy.conf.json`).
- Les liens « Se connecter » / « Créer un compte » de l'accueil et la page `/connexion` mènent à `{API}/auth/login` et `{API}/auth/register` par une navigation complète, pas par `HttpClient`.
- La page `auth/callback` lit les jetons dans le fragment (`#accessToken=…`), les retire aussitôt de l'URL, les garde dans `sessionStorage`, charge `GET /api/utilisateurs/moi`, puis ouvre le tableau de bord. En cas d'échec ou d'annulation, elle renvoie vers `/connexion?erreur=<message>`, qui affiche le message.
- `core/auth.interceptor.ts` ajoute `Authorization: Bearer …` à chaque appel `/api/**`. Il rafraîchit le jeton (15 min) avant son expiration, ou après un 401, et rejoue la requête.
- La session survit à un rechargement de page, pas à la fermeture de l'onglet. « Se déconnecter » ferme aussi la session Keycloak.
- Seuls l'utilisateur et la connexion viennent de l'API. Les candidatures, entreprises, etc. restent sur les données de démo (`core/services/README.md`).

Le thème se modifie dans `keycloak/themes/jobtrack/login` : `resources/css/jobtrack.css` pour le style, `messages/messages_fr.properties` pour les textes, `register.ftl` et `login-update-profile.ftl` (copies des pages de `keycloak.v2`) pour l'inscription en deux temps. En `start-dev`, il suffit de recharger la page Keycloak.

## E-mails (Mailtrap)

Les e-mails passent par le serveur SMTP de **Mailtrap** (bac à sable : tout est capturé dans la boîte Mailtrap, rien n'est livré aux vraies adresses). Les identifiants ne sont jamais dans le dépôt :

1. Copier `.env.example` en `.env` (ignoré par git) et y mettre `MAIL_USERNAME` / `MAIL_PASSWORD` de la boîte Mailtrap (*Email Testing → Inbox → SMTP*).
2. Keycloak et l'API les lisent au démarrage (`docker compose up -d`). Pour une API lancée hors Docker, exporter les mêmes variables (`set -a; . ../.env; set +a`).

**Inscription en deux temps : rien de personnel avant la vérification de l'adresse.**
1. « Créer mon compte » ne demande que l'**adresse e-mail**. Keycloak envoie un lien de vérification et s'arrête sur « Vérification du courriel » (bouton pour renvoyer le lien). À ce stade, le compte Keycloak ne contient que l'adresse : ni nom, ni mot de passe.
2. Le lien ouvert, Keycloak demande le **mot de passe** (action « Mettre à jour le mot de passe »), puis le **prénom et le nom** (« Complétez votre profil », action « Mettre à jour le profil », ajoutée à tout nouveau compte et placée après la vérification).
3. Retour dans l'application ; l'API crée l'étudiant en base à ce moment-là seulement : elle refuse tout jeton dont `email_verified` n'est pas vrai (403).

Mise en œuvre (`keycloak/realm-jobtrack.json` et thème) : prénom et nom sont facultatifs dans le profil utilisateur Keycloak (sinon l'inscription les exigerait) ; `register.ftl` les masque ; `login-update-profile.ftl` les rend obligatoires. L'absence de mot de passe à l'inscription est le comportement de Keycloak 26.8 quand la vérification d'adresse est activée. Les comptes du seed sont déjà vérifiés et complets. Sans identifiants Mailtrap valides, l'e-mail ne part pas et un nouveau compte reste bloqué.

**Envoi des candidatures** : à la création d'une candidature, si l'envoi est demandé, l'API l'envoie au **contact e-mail de l'entreprise**, avec le CV et la lettre liés en pièces jointes. Expéditeur : `MAIL_FROM` (« Prénom Nom via JobTrack ») ; *Répondre à* : l'étudiant.
- Préférence par défaut : page **Paramètres** (`PATCH /api/utilisateurs/moi/preferences {"envoiAutomatique": true}`), désactivée par défaut.
- Au cas par cas : case « Envoyer la candidature par e-mail » du formulaire de création (champ `envoyerParEmail` de `POST /api/candidatures` ; absent = préférence). Les modifications ne renvoient rien.
- Résultat noté sur la candidature (`statutEmail`, `emailDestinataire`, `emailDate`) et affiché sur sa fiche : `ENVOYE`, `ECHEC` (serveur SMTP en panne : la candidature est quand même enregistrée) ou `SANS_CONTACT` (l'entreprise n'a pas d'e-mail).

**Relances.** Une candidature « Envoyé » sans nouvelle depuis 10 jours (depuis l'envoi, ou depuis la dernière relance) affiche un bouton « Relancer » dans la liste et sur sa fiche. Après confirmation, `POST /api/candidatures/{id}/relance` envoie au contact de l'entreprise un e-mail de relance (gabarits `mails/relance.html` / `.txt`, CV et lettre joints à nouveau), note `derniereRelance` et `nbRelances`, et le délai de 10 jours repart. Refus : 409 si la candidature n'est plus « Envoyé », si la relance est trop tôt ou si l'entreprise n'a pas d'e-mail (bouton désactivé, avec explication) ; 502 si le serveur de messagerie échoue (rien n'est enregistré).

**Gabarits des e-mails.**
- Candidature et relance (envoyées par l'API) : `backend/src/main/resources/mails/candidature.*` et `relance.*` (Thymeleaf ; les deux versions partent dans le même e-mail, la messagerie choisit). Variables : `bonjour`, `typeLibelle`, `typePoste`, `poste`, `entreprise`, `nomEtudiant`, `emailEtudiant`, `pieces`, `dateEnvoi` (`EnvoiCandidatureService`). Les valeurs saisies sont échappées dans la version HTML.
- Comptes (envoyés par Keycloak) : thème `keycloak/themes/jobtrack/email`. `html/template.ftl` donne la mise en page JobTrack à tous les e-mails Keycloak ; vérification d'adresse, mot de passe oublié, actions demandées par l'administrateur et changement d'adresse ont leurs propres textes (`html/`, `text/`, `messages/messages_fr|en.properties`). En `start-dev`, une modification est prise en compte au prochain e-mail.

**Connexion avec GitHub.** Keycloak propose « Se connecter avec GitHub » sur sa page de connexion (fournisseur d'identité `github` du royaume, désactivé par défaut).
1. Sur GitHub : *Settings → Developer settings → OAuth Apps → New OAuth App*. *Homepage URL* : `http://localhost:4200` ; *Authorization callback URL* : `http://localhost:8081/realms/jobtrack/broker/github/endpoint`.
2. Dans `.env` : `GITHUB_ENABLED=true`, `GITHUB_CLIENT_ID=…`, `GITHUB_CLIENT_SECRET=…` (le secret généré sur la page de l'application).
3. Appliquer : sur une base neuve, `docker compose up -d` suffit (le royaume lit ces variables à l'import) ; sur une base existante, renseigner Client ID / Client Secret et activer *Identity providers → github* dans la console Keycloak (ou `docker compose down -v`, qui efface les comptes créés).

Premier passage par GitHub : Keycloak lit l'adresse e-mail principale **vérifiée par GitHub** (portée `user:email`) et la considère comme vérifiée (*Trust email*) : pas de lien de vérification. Il demande ensuite de compléter le profil (prénom et nom, pré-remplis depuis GitHub), comme après une inscription. Si un compte JobTrack existe déjà avec la même adresse, Keycloak propose de les lier après confirmation (mot de passe du compte existant ou lien par e-mail). L'API reste inchangée : un compte GitHub devient un `ETUDIANT` comme les autres.

## Architecture

```
             ┌─ :4200  ──▶ frontend (Angular, statique, nginx)
Navigateur ──┼─ :8081  ──▶ Keycloak ── émet un JWT (connexion / inscription)
(localhost)  └─ :8080  ──▶ Spring Boot ──▶ MySQL
                           vérifie le JWT (émetteur localhost:8081, clés lues sur http://keycloak:8080)
```

- **Keycloak gère les comptes** : inscription, connexion, déconnexion, mot de passe, modification du profil (pages en français). Spring ne stocke aucun mot de passe.
- **Utilisateur local** : au premier appel, créer une ligne `utilisateur` liée au compte Keycloak (`keycloakId` = claim `sub`) et la resynchroniser (nom, prénom, email) à chaque requête.
- **Isolation des données** : toutes les requêtes filtrent par l'utilisateur connecté. Une ressource d'un autre utilisateur renvoie **404**, comme si elle n'existait pas.
- **Rôles** : stockés en base (`utilisateur.role`), lus à chaque requête par `security/RolesDepuisBase`, vérifiés par `@PreAuthorize` sur chaque endpoint (refus : **403** JSON). Les comptes et leur rôle sont créés par le seed Liquibase (`db/changelog/data/002-comptes-et-roles.sql`) ; un compte créé par l'inscription Keycloak devient `ETUDIANT`.

| Rôle | Endpoints |
|---|---|
| `ETUDIANT` | `PATCH /api/utilisateurs/moi/preferences`, `/api/entreprises`, `/api/candidatures`, `/api/documents`, `/api/entretiens`, `/api/statistiques` (ses propres données) |
| `SUPER_ADMIN` | `GET /api/admin/etudiants?q=&page=&size=&sort=` (liste + nombre de candidatures), `GET /api/admin/etudiants/{id}` (fiche + statistiques), `GET /api/admin/statistiques` (chiffres de la plateforme). Lecture seule ; pas d'accès aux endpoints étudiant. |
| Les deux | `GET /api/utilisateurs/moi` (profil, `role`, `envoiAutomatique`) |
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
