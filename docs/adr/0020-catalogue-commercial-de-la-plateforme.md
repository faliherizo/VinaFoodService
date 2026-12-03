# ADR 0020 — Catalogue commercial de la plateforme : schéma `plateforme`, offres et licences nommées

- **Statut :** Accepté · **Date :** 2026-11-18

## Contexte
Les offres de la plateforme introduisent des **offres** (modules inclus et optionnels, quota de licences nommées, plafond) attribuées aux tenants ; la préfacturation
y ajoutera une grille tarifaire et des préfactures. Ces données appartiennent à l'**éditeur**, pas à un tenant : elles n'ont pas de
`locataire_id` propriétaire. Or le schéma `locataire` impose, par l'inspection du catalogue PostgreSQL (`InspectionCatalogueTest`),
le tenant en tête de chaque clé primaire, et seul le registre des tenants reconnaît la portée plateforme (ADR 0011). Le plafond de
licences doit en outre être contrôlé par le module `identite`, dans la portée du tenant, sans lui ouvrir le catalogue.

## Options
1. **Offres en configuration** (`vinafood.offres` dans `application.yml`) : non modifiables depuis la console, redéploiement à chaque offre
   commerciale. Rejeté (règle « tout est dynamique »).
2. **Offre copiée dans le registre de chaque tenant** (JSONB) : pas de catalogue partagé, une offre modifiée doit l'être tenant par
   tenant, préfacturation sans référentiel commun. Rejeté.
3. **Rôle PostgreSQL distinct ou base séparée pour l'éditeur** : seconde connexion et seconde exploitation pour quelques tables.
   Rejeté pour l'instant ; reste possible si la console est extraite.
4. **Schéma `plateforme` sous RLS forcée**, réservé à la portée plateforme, avec une lecture restreinte, dans la portée d'un tenant,
   à sa **propre** offre.

## Décision
Option 4.
- Schéma `plateforme` : données de l'éditeur seulement (`plateforme.offre` ; grille et préfactures). Chaque
  table a la RLS forcée et la politique `isolation_plateforme` : lecture et écriture en portée plateforme ; en portée de tenant,
  lecture de la seule offre désignée par la ligne du registre que sa RLS lui montre ; aucune écriture.
- L'inspection du catalogue est **étendue, non affaiblie** : la portée plateforme n'est reconnue que par le registre des tenants et par
  les tables du schéma `plateforme` ; chaque table de ce schéma a la RLS forcée et sa politique. `PorteePlateforme` reste réservée au
  module `locataire` (ArchUnit). Les ports de lecture du catalogue portent `@RegistrePlateforme` ; le port de domaine
  `OffreRepository`, qui ne peut porter d'annotation applicative, est désigné par un **identifiant de l'éditeur** (`OffreId`) : la
  règle ArchUnit 9 admet ces identifiants, énumérés nominativement, à la place du tenant, et une règle nouvelle les cantonne au
  module `locataire`.
- Persistance en Spring Data JPA (ADR 0009) ; l'abonnement est la colonne `offre_id` du registre (clé étrangère vers l'offre).
- **Licence nommée = utilisateur actif du tenant**. `identite` publie le décompte (`LicencesActives`, port commun) et contrôle
  le plafond (`PlafondLicences`, port commun publié par `locataire`) à l'inscription et à la réactivation d'un utilisateur.
- L'accès fonctionnel reste appliqué par ADR 0019 (permissions retirées à la résolution) : l'offre ne fait que borner les modules
  activables et fixer l'état initial à l'attribution.

## Conséquences
- (+) Offres et tarifs modifiables depuis la console ; un seul catalogue ; la RLS reste forcée partout, y compris sur les données de
  l'éditeur ; un tenant ne lit que son offre.
- (−) Deuxième schéma reconnu par la portée plateforme : toute nouvelle table de la portée doit y résider (règle vérifiée).
- (−) Le contrôle du plafond lit puis écrit sans verrou : deux inscriptions simultanées peuvent dépasser le plafond d'une licence ;
  le dépassement est visible dans le décompte et facturé. Accepté plutôt qu'un verrou par tenant sur chaque inscription.
- (−) Licences **concurrentes** (sessions simultanées) non mesurées : elles exigent la connexion OIDC ; à reprendre avec elle.
