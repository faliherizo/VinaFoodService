# ADR 0106 — Gabarit de référentiels appliqué à l'inscription d'un tenant

- **Statut :** Accepté · **Date :** 2026-12-03 · **Story :** VF-00b · **Exigences :** ENF-35 (aucune référence fonctionnelle
  statique), EF-61 (paramètres configurables par l'organisation) · **Complète :** ADR 0005, ADR 0011

## Contexte
L'ADR 0005 fait de chaque liste fonctionnelle une donnée du tenant : types de repas, unités, allergènes, causes de pertes, etc.
Un donneur d'ordre qui vient d'être inscrit n'a donc aucune liste. Le document 08_referentiels_dynamiques.md (§1, §2) prévoit
deux choses :
- un **gabarit** de 23 types, avec leurs valeurs initiales, appliqué à la création du tenant ;
- les mêmes valeurs dans les données de démonstration (contexte Liquibase `demo`).

Le socle VinaMedic n'appliquait rien à l'inscription. Ses données de démonstration étaient des listes de santé.

## Options
1. **Changeset Liquibase par tenant** : impossible pour un tenant inscrit après le déploiement.
2. **Gabarit en base de plateforme**, éditable par l'opératrice : un nouvel écran, de nouvelles tables et de nouvelles
   permissions, pour un besoin qui n'est pas exprimé.
3. **Gabarit en ressource versionnée** (JSON livré avec l'application), choisi par configuration, appliqué par un écouteur de
   l'événement `LocataireInscrit` dans la transaction de l'inscription.

## Décision
**Option 3.**
- Le gabarit `referentiel/gabarits/services-alimentaires.json` est versionné ; la propriété `vinafood.referentiel.gabarit`
  désigne le gabarit appliqué.
- Le port `GabaritsReferentiels` relève de la couche application ; son adaptateur ne lit que le classpath, avec un code borné
  à `[a-z0-9-]`.
- `InscrireLocataireGestionnaire` publie `LocataireInscrit` dans son unité de travail (`TransactionPlateforme`).
  `LocataireInscritEcouteur` (module `referentiel`) appelle `AppliquerGabaritGestionnaire`, qui crée les catalogues et leurs
  valeurs sous la portée RLS du nouveau tenant. Un échec annule l'inscription.
- Une seule entrée au journal de configuration (`referentiel.gabarit.appliquer`) nomme le gabarit appliqué.
- Les valeurs s'ordonnent par pas de 10, et leur effet commence au jour de l'inscription.
- Les tenants de démonstration reçoivent le même gabarit par `referentiel/demo-gabarit.sql`. Ce fichier est **généré** par
  `scripts/generer_demo_gabarit.py`, et `PariteDemoGabaritTest` vérifie qu'il concorde avec le JSON. Les catalogues de santé
  de la démonstration sont retirés.

## Conséquences
- Le gabarit change par une livraison, pas par l'opératrice. Une évolution ne touche que les tenants inscrits ensuite ; les
  tenants existants gardent leurs listes, qu'ils ont pu modifier.
- **Reportés** à la première story qui en a besoin :
  - les **attributs de valeur** (facteur d'unité, pictogramme d'allergène, heure de service, bornes de coût, dates de saison) ;
  - la **hiérarchie** des catégories de denrées.

  Chaque fois, le gabarit s'enrichit avec la story concernée.
- L'inscription écrit environ 140 lignes de plus ; c'est une opération rare de la console.
- Un autre secteur (par exemple la restauration collective scolaire) s'ajoute par un nouveau fichier de gabarit, sans code.
