--liquibase formatted sql

-- Comptes et rôles (rôle stocké dans utilisateur.role, lu par l'API à chaque requête) :
--   SUPER_ADMIN : admin@jobtrack.local       (mot de passe Keycloak : admin) — consultation globale, /api/admin/**
--   ETUDIANT    : binta.sow@jobtrack.local   (mot de passe Keycloak : demo)
--   ETUDIANT    : ousmane.ba@jobtrack.local  (mot de passe Keycloak : demo)
-- (demo@jobtrack.local, ETUDIANT, est créé par 001-donnees-demo.sql.)
-- Les keycloak_id sont ceux des utilisateurs du royaume (keycloak/realm-jobtrack.json).
-- Un compte créé par l'inscription Keycloak reçoit le rôle ETUDIANT à sa première connexion.

--changeset jobtrack:comptes-et-roles runAlways:true
--preconditions onFail:MARK_RAN
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM utilisateur WHERE keycloak_id = '1f0a9c2e-5b7d-4e3a-8c61-2d4f6a8b0c1e'

INSERT INTO utilisateur (keycloak_id, email, nom, prenom, role) VALUES ('1f0a9c2e-5b7d-4e3a-8c61-2d4f6a8b0c1e', 'admin@jobtrack.local', 'Admin', 'Super', 'SUPER_ADMIN');
INSERT INTO utilisateur (keycloak_id, email, nom, prenom, role) VALUES ('3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f', 'binta.sow@jobtrack.local', 'Sow', 'Binta', 'ETUDIANT');
INSERT INTO utilisateur (keycloak_id, email, nom, prenom, role) VALUES ('6d8f0b2c-4e5a-4b7c-8d9e-0a1b2c3d4e6f', 'ousmane.ba@jobtrack.local', 'Ba', 'Ousmane', 'ETUDIANT');

-- Binta Sow : 2 entreprises, 3 candidatures (entretien, envoyé, refusé)
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Kora Digital', 'Agence web', 'Dakar', 'https://kora-digital.example', 'Khady Gueye', 'jobs@kora-digital.example', NULL, (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f'));
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Diambar Logistique', 'Transport et logistique', 'Thiès', NULL, NULL, 'rh@diambar.example', '+221 33 951 00 00', (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f'));

INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Développeuse full-stack', 'STAGE', '2026-11-03', 'ENTRETIEN', 'LinkedIn', NULL, (SELECT id FROM entreprise WHERE nom = 'Kora Digital' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')), (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-11-03 09:00:00', (SELECT id FROM candidature WHERE poste = 'Développeuse full-stack' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'ENTRETIEN', '2026-11-25 14:00:00', (SELECT id FROM candidature WHERE poste = 'Développeuse full-stack' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')));
INSERT INTO entretien (date_heure, mode, lieu_ou_lien, notes, candidature_id) VALUES ('2026-12-17 10:00:00', 'VISIO', 'https://meet.example/kora', NULL, (SELECT id FROM candidature WHERE poste = 'Développeuse full-stack' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')));

INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Analyste logistique', 'EMPLOI', '2026-11-20', 'ENVOYE', 'Site de l''entreprise', NULL, (SELECT id FROM entreprise WHERE nom = 'Diambar Logistique' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')), (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-11-20 09:00:00', (SELECT id FROM candidature WHERE poste = 'Analyste logistique' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')));

INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Stage DevOps', 'STAGE', '2026-10-10', 'REFUSE', 'Candidature spontanée', NULL, (SELECT id FROM entreprise WHERE nom = 'Kora Digital' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')), (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-10-10 09:00:00', (SELECT id FROM candidature WHERE poste = 'Stage DevOps' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'REFUSE', '2026-10-24 11:00:00', (SELECT id FROM candidature WHERE poste = 'Stage DevOps' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '3c5e7a9b-1d2f-4a6c-9e8b-7f1a2c3d4e5f')));

-- Ousmane Ba : 1 entreprise, 1 candidature acceptée
INSERT INTO entreprise (nom, secteur, ville, site_web, contact_nom, contact_email, contact_tel, utilisateur_id) VALUES ('Sunu Assurances', 'Assurance', 'Dakar', 'https://sunu-assurances.example', 'Pape Ndiaye', NULL, '+221 33 889 00 00', (SELECT id FROM utilisateur WHERE keycloak_id = '6d8f0b2c-4e5a-4b7c-8d9e-0a1b2c3d4e6f'));

INSERT INTO candidature (poste, type, date_envoi, statut, source, notes, entreprise_id, utilisateur_id) VALUES ('Chargé d''études actuarielles', 'EMPLOI', '2026-10-20', 'ACCEPTE', 'Forum TDSI', 'CDI à partir de janvier.', (SELECT id FROM entreprise WHERE nom = 'Sunu Assurances' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '6d8f0b2c-4e5a-4b7c-8d9e-0a1b2c3d4e6f')), (SELECT id FROM utilisateur WHERE keycloak_id = '6d8f0b2c-4e5a-4b7c-8d9e-0a1b2c3d4e6f'));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES (NULL, 'ENVOYE', '2026-10-20 09:00:00', (SELECT id FROM candidature WHERE poste = 'Chargé d''études actuarielles' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '6d8f0b2c-4e5a-4b7c-8d9e-0a1b2c3d4e6f')));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENVOYE', 'ENTRETIEN', '2026-10-27 10:00:00', (SELECT id FROM candidature WHERE poste = 'Chargé d''études actuarielles' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '6d8f0b2c-4e5a-4b7c-8d9e-0a1b2c3d4e6f')));
INSERT INTO historique_statut (ancien_statut, nouveau_statut, date, candidature_id) VALUES ('ENTRETIEN', 'ACCEPTE', '2026-11-06 17:00:00', (SELECT id FROM candidature WHERE poste = 'Chargé d''études actuarielles' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '6d8f0b2c-4e5a-4b7c-8d9e-0a1b2c3d4e6f')));
INSERT INTO entretien (date_heure, mode, lieu_ou_lien, notes, candidature_id) VALUES ('2026-10-30 15:00:00', 'PRESENTIEL', 'Dakar, Plateau', 'Entretien avec le directeur technique.', (SELECT id FROM candidature WHERE poste = 'Chargé d''études actuarielles' AND utilisateur_id = (SELECT id FROM utilisateur WHERE keycloak_id = '6d8f0b2c-4e5a-4b7c-8d9e-0a1b2c3d4e6f')));
