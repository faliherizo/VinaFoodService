# ADR 0029 — Aide contextuelle : contenu de l'éditeur dans les ressources du client, complément du tenant en configuration

- **Statut :** Accepté · **Date :** 2026-11-19 (accepté le 2026-11-20)

## Contexte
La solution doit offrir une aide contextuelle en français, avec des aide-mémoire intégrés. L'aide décrit un écran
précis : elle change quand l'écran change. Le tenant souhaite ajouter ses consignes locales. Contraintes : multilingue avec parité
vérifiée (règle 13), aucune référence fonctionnelle figée (ADR 0005), accessibilité WCAG 2.2 AA, dont **3.2.6 aide constante**, et
aucune injection de contenu actif.

## Options
1. **Tout le contenu dans les ressources du client** (i18n) : versionné avec l'écran, parité déjà testée, aucune requête ; aucune
   personnalisation par le tenant.
2. **Tout le contenu en base**, modifiable par le tenant (catalogue de textes) : personnalisable, mais le contenu de l'éditeur se
   désynchronise des écrans livrés, doit être repris par migration à chaque version, et une quarantaine de contenus × 2 langues sont à charger dans
   chaque tenant.
3. **Site de documentation externe** (wiki, PDF) ouvert par lien profond : hors de l'application, contexte perdu, accessibilité et
   disponibilité hors de notre contrôle en installation dédiée.
4. **Contenu de l'éditeur dans le client, complément du tenant en base** (module `configuration`), affiché après le contenu de
   l'éditeur, en texte structuré (paragraphes, liens).
5. Complément du tenant en HTML ou Markdown libre : expressif, mais exige un assainisseur et ne garantit ni la structure ni
   l'accessibilité du rendu.

## Décision
**Option 4**, avec un complément en **blocs typés** (option 5 écartée).
- Clé d'écran portée par le `handle` de chaque route (repli sur la vue des repères) ; un test du client exige une aide fr-CA et en-CA
  pour chaque route : un écran ne peut pas être livré sans son aide.
- Bouton « Aide » unique dans le bandeau du gabarit (même place sur chaque écran, 3.2.6), modale native `<dialog>`.
- Complément : agrégat `ComplementAide` du module `configuration` (Spring Data JPA, RLS forcée), écrit par `configuration.administrer`,
  journalisé comme configuration (ADR 0013), lu par toute session authentifiée du tenant ; liens `https://` ou chemins internes
  seulement ; rendu par React en texte (jamais `dangerouslySetInnerHTML`).
- Mise en œuvre (20 novembre 2026) : écritures en `POST /api/v1/configuration/aides/{cle}` et `POST …/{cle}/retrait` plutôt que
  `PUT`/`DELETE`, faute de ces verbes dans le client HTTP commun (même convention que les autres écritures du module) ; le
  complément et ses écrans vivent dans le module client `configuration` (`BoutonAide`, `ContenuAide`, `ModaleAide`, `PageAide`,
  `PageAidesTenant`), le gabarit `routes.tsx` fournit les clés d'aide des routes et filtre celles de la page « Aide » par le même
  filtre de permissions que le menu.

## Conséquences
- (+) L'aide de l'éditeur évolue avec l'écran, dans le même changement, et sa parité de langue est vérifiée par les tests existants.
- (+) Le tenant ajoute ses consignes sans pouvoir altérer ni masquer l'aide de l'éditeur ; aucun vecteur d'injection.
- (+) La vérification axe-core de chaque écran s'étend à sa modale d'aide sans code de plus (liste `ecrans.json`).
- (−) Corriger une coquille de l'aide de l'éditeur exige une livraison du client.
- (−) Le tenant ne peut pas remplacer le texte de l'éditeur ; s'il le faut, un ADR ultérieur ajoutera un mode « remplacement ».
- (−) Une route renommée rend orphelin le complément de son ancienne clé : l'écran d'administration liste les orphelins.
