--liquibase formatted sql

-- Données de démonstration pour le compte Keycloak demo@jobtrack.local (mot de passe : demo).
-- runAlways : le schéma est recréé à chaque démarrage (create-drop), les données doivent l'être aussi.
-- La précondition évite les doublons si le schéma n'a pas été recréé.
-- Pas de documents : un document a besoin d'un vrai fichier PDF sur le disque (à importer pendant la démo).

--changeset jobtrack:donnees-demo runAlways:true
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'

-- Utilisateur (même id que l'utilisateur du royaume Keycloak importé), rôle ETUDIANT
INSERT INTO utilisateur (keycloak_id, email, nom, prenom, role) VALUES ('8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b', 'demo@jobtrack.local', 'Martin', 'Camille', 'ETUDIANT');

-- Entreprises
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Atlas Informatique', 'Services numériques', 'Dakar', 'https://atlas-informatique.example', 'Awa Ndiaye', 'recrutement@atlas-informatique.example', '+221 33 800 10 10', (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Baobab Data', 'Data et IA', 'Dakar', 'https://baobab-data.example', 'Moussa Diop', 'talents@baobab-data.example', '+221 33 800 20 20', (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Nimbus Cloud', 'Cloud et hébergement', 'Thiès', 'https://nimbus-cloud.example', 'Fatou Sarr', 'rh@nimbus-cloud.example', NULL, (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Sahel Fintech', 'Finance et paiement mobile', 'Dakar', 'https://sahel-fintech.example', 'Ibrahima Fall', NULL, '+221 77 500 30 30', (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Cyberia Sécurité', 'Cybersécurité', 'Saint-Louis', 'https://cyberia.example', NULL, 'jobs@cyberia.example', NULL, (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Teranga Telecom', 'Télécommunications', 'Dakar', 'https://teranga-telecom.example', 'Mariama Ba', 'carrieres@teranga-telecom.example', '+221 33 800 60 60', (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));

-- Candidatures (statut final), avec leur historique et leurs entretiens
-- Développeur Java — Atlas Informatique — ACCEPTE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Développeur Java', 'STAGE', '2026-09-15', 'ACCEPTE', 'Site de l''entreprise', 'Stage de 6 mois, équipe back-end.', (SELECT id FROM entreprise WHERE nom = 'Atlas Informatique'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-09-15 09:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur Java'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'ENTRETIEN', '2026-09-25 11:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur Java'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENTRETIEN', 'ACCEPTE', '2026-10-02 16:30:00', (SELECT id FROM candidature WHERE poste = 'Développeur Java'));
INSERT INTO entretien (date_heure, mode, lieu_ou_lien, notes, candidature_id) VALUES ('2026-09-29 10:00:00', 'VISIO', 'https://meet.example/atlas-java', 'Entretien technique : Spring, SQL.', (SELECT id FROM candidature WHERE poste = 'Développeur Java'));

-- Data analyst — Baobab Data — REFUSE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Data analyst', 'EMPLOI', '2026-09-22', 'REFUSE', 'LinkedIn', NULL, (SELECT id FROM entreprise WHERE nom = 'Baobab Data'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-09-22 09:00:00', (SELECT id FROM candidature WHERE poste = 'Data analyst'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'REFUSE', '2026-10-08 09:15:00', (SELECT id FROM candidature WHERE poste = 'Data analyst'));

-- Développeur Angular — Atlas Informatique — REFUSE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Développeur Angular', 'STAGE', '2026-10-06', 'REFUSE', 'Salon de l''emploi', 'Rencontré au salon TDSI.', (SELECT id FROM entreprise WHERE nom = 'Atlas Informatique'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-10-06 09:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur Angular'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'ENTRETIEN', '2026-10-15 10:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur Angular'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENTRETIEN', 'REFUSE', '2026-10-27 14:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur Angular'));
INSERT INTO entretien (date_heure, mode, lieu_ou_lien, notes, candidature_id) VALUES ('2026-10-20 14:00:00', 'PRESENTIEL', 'Atlas Informatique, Plateau, Dakar', NULL, (SELECT id FROM candidature WHERE poste = 'Développeur Angular'));

-- Ingénieur DevOps — Nimbus Cloud — ENTRETIEN
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Ingénieur DevOps', 'EMPLOI', '2026-10-14', 'ENTRETIEN', 'Recommandation', 'Recommandée par un ancien de la promo.', (SELECT id FROM entreprise WHERE nom = 'Nimbus Cloud'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-10-14 09:00:00', (SELECT id FROM candidature WHERE poste = 'Ingénieur DevOps'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'ENTRETIEN', '2026-12-09 17:00:00', (SELECT id FROM candidature WHERE poste = 'Ingénieur DevOps'));
INSERT INTO entretien (date_heure, mode, lieu_ou_lien, notes, candidature_id) VALUES ('2026-12-21 09:30:00', 'VISIO', 'https://meet.example/nimbus-devops', 'Préparer Docker et CI/CD.', (SELECT id FROM candidature WHERE poste = 'Ingénieur DevOps'));

-- Développeur full stack — Sahel Fintech — ENVOYE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Développeur full stack', 'STAGE', '2026-10-27', 'ENVOYE', 'Site de l''entreprise', NULL, (SELECT id FROM entreprise WHERE nom = 'Sahel Fintech'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-10-27 09:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur full stack'));

-- Analyste sécurité — Cyberia Sécurité — ENTRETIEN
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Analyste sécurité', 'STAGE', '2026-11-05', 'ENTRETIEN', 'Candidature spontanée', NULL, (SELECT id FROM entreprise WHERE nom = 'Cyberia Sécurité'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-11-05 09:00:00', (SELECT id FROM candidature WHERE poste = 'Analyste sécurité'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'ENTRETIEN', '2026-11-12 08:45:00', (SELECT id FROM candidature WHERE poste = 'Analyste sécurité'));
INSERT INTO entretien (date_heure, mode, lieu_ou_lien, notes, candidature_id) VALUES ('2026-11-19 10:00:00', 'PRESENTIEL', 'Cyberia Sécurité, Saint-Louis', 'Premier entretien RH, bon contact.', (SELECT id FROM candidature WHERE poste = 'Analyste sécurité'));
INSERT INTO entretien (date_heure, mode, lieu_ou_lien, notes, candidature_id) VALUES ('2026-12-22 11:00:00', 'TELEPHONE', NULL, 'Second entretien avec le responsable technique.', (SELECT id FROM candidature WHERE poste = 'Analyste sécurité'));

-- Développeur back-end Spring — Nimbus Cloud — ENVOYE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Développeur back-end Spring', 'STAGE', '2026-11-12', 'ENVOYE', 'LinkedIn', NULL, (SELECT id FROM entreprise WHERE nom = 'Nimbus Cloud'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-11-12 09:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur back-end Spring'));

-- Data engineer — Baobab Data — REFUSE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Data engineer', 'EMPLOI', '2026-11-20', 'REFUSE', 'Site de l''entreprise', NULL, (SELECT id FROM entreprise WHERE nom = 'Baobab Data'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-11-20 09:00:00', (SELECT id FROM candidature WHERE poste = 'Data engineer'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'REFUSE', '2026-12-04 10:20:00', (SELECT id FROM candidature WHERE poste = 'Data engineer'));

-- Développeur mobile — Sahel Fintech — ENVOYE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Développeur mobile', 'STAGE', '2026-11-28', 'ENVOYE', 'Salon de l''emploi', 'Flutter ou Kotlin.', (SELECT id FROM entreprise WHERE nom = 'Sahel Fintech'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-11-28 09:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur mobile'));

-- Administrateur systèmes — Teranga Telecom — ENTRETIEN
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Administrateur systèmes', 'EMPLOI', '2026-12-03', 'ENTRETIEN', 'Site de l''entreprise', NULL, (SELECT id FROM entreprise WHERE nom = 'Teranga Telecom'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-12-03 09:00:00', (SELECT id FROM candidature WHERE poste = 'Administrateur systèmes'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'ENTRETIEN', '2026-12-08 15:00:00', (SELECT id FROM candidature WHERE poste = 'Administrateur systèmes'));
INSERT INTO entretien (date_heure, mode, lieu_ou_lien, notes, candidature_id) VALUES ('2026-12-17 15:00:00', 'PRESENTIEL', 'Teranga Telecom, Almadies, Dakar', 'Apporter une copie du diplôme.', (SELECT id FROM candidature WHERE poste = 'Administrateur systèmes'));

-- Développeur Java junior — Teranga Telecom — ENVOYE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Développeur Java junior', 'EMPLOI', '2026-12-10', 'ENVOYE', 'LinkedIn', NULL, (SELECT id FROM entreprise WHERE nom = 'Teranga Telecom'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-12-10 09:00:00', (SELECT id FROM candidature WHERE poste = 'Développeur Java junior'));

-- Chef de projet junior — Cyberia Sécurité — ENVOYE
INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Chef de projet junior', 'EMPLOI', '2026-12-14', 'ENVOYE', 'Recommandation', NULL, (SELECT id FROM entreprise WHERE nom = 'Cyberia Sécurité'), (SELECT id FROM utilisateur WHERE keycloak_id = '8b4c6a3e-0d2f-4e51-9a77-1c2d3e4f5a6b'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-12-14 09:00:00', (SELECT id FROM candidature WHERE poste = 'Chef de projet junior'));
