# Modèle de données — JobTrack

Ce document décrit le modèle de données prévu par le cahier des charges, et les corrections apportées au diagramme `diagramme_de_classeProjet.moo`.

Acteur principal : l'**étudiant**. Il ne voit que ses propres données.
Ajout par rapport au cahier des charges : un **super admin** qui consulte, en lecture seule, la liste des étudiants, leur fiche et les statistiques globales (rôle `Utilisateur.role`).

---

## 1. Diagramme de classes

```mermaid
classDiagram
    direction LR

    class Utilisateur {
        Long id
        String keycloakId
        String email
        String nom
        String prenom
        Role role
        boolean envoiAutomatique
    }
    class Entreprise {
        Long id
        String nom
        String secteur
        String ville
        String siteWeb
        String contactNom
        String contactEmail
        String contactTel
    }
    class Candidature {
        Long id
        String poste
        TypeCandidature type
        LocalDate dateEnvoi
        Statut statut
        String source
        String notes
        StatutEmail statutEmail
        String emailDestinataire
        LocalDateTime emailDate
    }
    class Document {
        Long id
        String nom
        TypeDocument type
        String cheminFichier
        LocalDate dateAjout
        long taille
    }
    class Entretien {
        Long id
        LocalDateTime dateHeure
        ModeEntretien mode
        String lieuOuLien
        String notes
    }
    class HistoriqueStatut {
        Long id
        Statut ancienStatut
        Statut nouveauStatut
        LocalDateTime date
    }

    Utilisateur "1" -- "0..*" Entreprise : possède
    Utilisateur "1" -- "0..*" Candidature : possède
    Utilisateur "1" -- "0..*" Document : possède
    Entreprise "1" -- "0..*" Candidature : concerne
    Candidature "0..*" -- "0..1" Document : cv
    Candidature "0..*" -- "0..1" Document : lettre
    Candidature "1" *-- "0..*" Entretien : planifie
    Candidature "1" *-- "0..*" HistoriqueStatut : trace
```

### Énumérations

| Enum | Valeurs | Remarque |
|---|---|---|
| `Statut` | `ENVOYE`, `ENTRETIEN`, `ACCEPTE`, `REFUSE` | Contient les transitions permises (`peutPasserA`) |
| `TypeCandidature` | `STAGE`, `EMPLOI` | |
| `TypeDocument` | `CV`, `LETTRE` | |
| `ModeEntretien` | `PRESENTIEL`, `VISIO`, `TELEPHONE` | |
| `Role` | `ETUDIANT`, `SUPER_ADMIN` | Stocké en base ; défaut `ETUDIANT` à la première connexion |
| `StatutEmail` | `ENVOYE`, `ECHEC`, `SANS_CONTACT` | Résultat de l'envoi de la candidature à l'entreprise (`null` : non demandé) |

### Tables

```
utilisateur       (id, keycloak_id, email, nom, prenom, role, envoi_automatique)
entreprise        (id, nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id)
candidature       (id, poste, type, date_envoi, statut, source, notes, utilisateur_id, entreprise_id, cv_id, lettre_id,
                   statut_email, email_destinataire, email_date)
document          (id, nom, type, chemin_fichier, date_ajout, taille, utilisateur_id)
entretien         (id, date_heure, mode, lieu_ou_lien, notes, candidature_id)
historique_statut (id, ancien_statut, nouveau_statut, date, candidature_id)
```

---

## 2. Corrections par rapport au diagramme `.moo`

Le fichier `.moo` n'a pas été modifié. Ces corrections sont à reporter dans PowerDesigner pour le rapport.

| Diagramme `.moo` | Modèle corrigé | Raison |
|---|---|---|
| `Utilisateur.motDePasse` | Supprimé, remplacé par `keycloakId` | Keycloak gère l'inscription, la connexion et les mots de passe |
| Toutes les associations en `0..1 — 0..*` | Côté « un » obligatoire (`1`) : propriétaire, entreprise d'une candidature, candidature d'un entretien ou d'une ligne d'historique | Une candidature sans entreprise ou sans propriétaire n'a pas de sens |
| Une seule association Candidature — Document | Deux associations : `cv` et `lettre` (0..1 chacune) | Le cahier des charges impose « 0 ou 1 CV ; 0 ou 1 lettre » |
| Types `TypeCandidature`, `TypeDocument`, `statutCandidature` non définis | Enums définies ; `statutCandidature` renommé `Statut` | |
| `Entretien.mode : String` | `ModeEntretien` (enum) | Valeurs fermées |
| `Utilisateur.id : long` | `Long` comme les autres | Cohérence |
| `Date` | `LocalDate` (dateEnvoi, dateAjout) / `LocalDateTime` (dateHeure, date) | Types Java modernes |
| — | `Document.taille` | Affichée au frontend, contrôle des 5 Mo |
| `Association_1` … `Association_7` | possède, concerne, cv, lettre, planifie, trace | Noms lisibles pour le rapport |

---

## 3. Règles de gestion

| Règle | Où |
|---|---|
| Une nouvelle candidature a le statut `ENVOYE` (1re ligne d'historique, `ancienStatut = null`) | `CandidatureService.creer` |
| Transitions : `ENVOYE → ENTRETIEN, ACCEPTE, REFUSE` ; `ENTRETIEN → ACCEPTE, REFUSE` ; sinon 409 | `Statut.peutPasserA`, `CandidatureService.changerStatut` |
| Chaque changement de statut est daté dans l'historique | `CandidatureService.changerStatut` (seul point qui modifie le statut) |
| Ajouter un entretien à une candidature `ENVOYE` la passe à `ENTRETIEN` | `EntretienService` |
| Une entreprise liée à des candidatures ne peut pas être supprimée (409) | `EntrepriseService.supprimer` |
| Supprimer une candidature supprime ses entretiens et son historique | Cascade JPA sur `Candidature` |
| Supprimer un document le détache des candidatures | `DocumentService.supprimer` |
| Documents : PDF uniquement, 5 Mo maximum | `DocumentService` |
| Le CV et la lettre liés appartiennent à l'utilisateur et sont du bon type (409 sinon) | `CandidatureService` |
| Relance : `ENVOYE` depuis 10 jours ou plus | `GET /api/candidatures/relances` |
| Taux d'entretien = candidatures avec au moins un entretien ÷ total | `StatistiquesService` |
| Chaque utilisateur ne voit que ses données ; sinon 404 | Toutes les requêtes filtrent par `utilisateurId` |
| Endpoints étudiant réservés à `ETUDIANT`, endpoints `/api/admin/**` à `SUPER_ADMIN` ; sinon 403 | `@PreAuthorize` sur chaque endpoint, rôle lu en base par `RolesDepuisBase` |
| Un compte créé par l'inscription Keycloak est `ETUDIANT` | `Utilisateur.role` (valeur par défaut) |
| L'adresse e-mail doit être vérifiée (lien envoyé à l'inscription) ; sinon aucun droit | Keycloak `verifyEmail`, `RolesDepuisBase` (claim `email_verified`) |
| Mot de passe, prénom et nom ne sont demandés qu'après la vérification de l'adresse | Actions requises Keycloak (`UPDATE_PASSWORD`, `UPDATE_PROFILE` après `VERIFY_EMAIL`), thème `register.ftl` |
| À la création, envoi par e-mail au contact de l'entreprise si demandé (case, sinon préférence) ; un échec n'empêche pas l'enregistrement | `CandidatureService.creer`, `EnvoiCandidatureService` |
