-- Exécuté uniquement à la première création du volume MySQL.
-- Keycloak stocke ses comptes dans sa propre base, sur le même serveur MySQL.
CREATE DATABASE IF NOT EXISTS keycloak CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON keycloak.* TO 'jobtrack'@'%';
FLUSH PRIVILEGES;
