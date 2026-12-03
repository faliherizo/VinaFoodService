-- Rôle de connexion de l'API : ni propriétaire des tables, ni superutilisateur, ni BYPASSRLS, pour que les politiques RLS
-- s'appliquent toujours à lui (ADR 0004). Liquibase migre avec le propriétaire (POSTGRES_USER).
-- Mot de passe de DÉVELOPPEMENT uniquement (Docker Compose local et Testcontainers).
CREATE ROLE vinafood_application LOGIN PASSWORD 'vinafood_application' NOSUPERUSER NOCREATEDB NOCREATEROLE NOBYPASSRLS;
