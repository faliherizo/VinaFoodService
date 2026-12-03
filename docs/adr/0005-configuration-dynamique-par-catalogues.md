# ADR 0005 — Aucune référence fonctionnelle figée : catalogues et configurations versionnés

- **Statut :** Accepté · **Date :** 2026-11-09

## Contexte
Les listes (pathogènes, types d'isolement, types d'installation, identifiants patient), règles, seuils, formulaires et workflows
varient d'un tenant à l'autre et dans le temps (changements ministériels, DV-p.13). Une valeur codée en dur obligerait à livrer
une version par client.

## Options
1. Énumérations dans le code et branches par client : rejeté (une version par client, contraire à CT-10.09).
2. Paramètres libres clé/valeur non typés : rejeté (aucune validation, aucune traçabilité, `dict` non typé traversant les couches).
3. **Catalogues typés par domaine + configurations versionnées validées par schéma**, et **stratégies du code** choisies par la configuration.

## Décision
Option 3.
- **Catalogue générique** (`CATALOGUE`, `VALEUR_CATALOGUE`) pour les listes simples, avec libellés par langue, ordre, période d'effet.
- **Référentiels typés** quand une valeur porte un comportement (ex. `TypeIdentifiant` : validation, sensibilité, masquage).
- **Configurations versionnées** (`CONFIGURATION`, `VERSION_CONFIGURATION`) pour formulaires, workflows, menus : contenu JSON validé
  par un schéma versionné, cycle brouillon → publication, version immuable.
- Le code ne contient que des **stratégies** identifiées par un code (`LUHN`, `MOTIF`, type de critère de règle, format d'export) ;
  en ajouter une = ajouter une classe et l'enregistrer (principe ouvert/fermé). Aucune expression exécutable fournie par un administrateur.
- Les migrations Liquibase ne contiennent **aucune donnée client** ; les valeurs de départ viennent d'un **gabarit d'amorçage** appliqué
  à la création du tenant (et du contexte `demo` en développement).
- Les libellés d'interface du client restent dans les fichiers i18n ; les libellés **de données** configurées vivent dans `libelles` (JSON par langue).

## Conséquences
- (+) Une version sert tous les tenants ; un changement de liste ne demande aucun déploiement.
- (−) Les écrans doivent gérer des listes inconnues à la compilation (rendu générique, tests avec plusieurs jeux de configuration).
- (−) Gouvernance nécessaire (approbation des changements cliniques), outillée par le cycle de publication.
