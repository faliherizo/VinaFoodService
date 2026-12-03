# ADR 0031 — Archivage des données échues dans un schéma dédié, disposition clinique approuvée

- **Statut :** Accepté (décision de l'utilisatrice, 20 novembre 2026)

## Contexte
La plateforme d'origine exigeait conservation, **archivage** et **disposition** par famille (clinique, surveillance, administrative, audit),
avec la traçabilité de chaque opération ; le calendrier de conservation de l'organisme n'est pas transmis. La rétention détruit déjà, par une
fonction de base unique à liste blanche (ADR 0015), des traces administratives et d'audit. Il faut maintenant sortir des écrans courants
les données échues sans les détruire, les rendre consultables par une permission distincte, puis les détruire — sur approbation d'une
seconde personne pour les familles clinique et surveillance.

## Options
1. **Schéma `archive` dédié** : la fonction de base copie chaque ligne échue (et ses lignes filles) dans `archive.document` (JSONB, famille,
   catégorie, identifiant source, date de référence) puis la retire de la table opérationnelle ; consultation et disposition relèvent du
   module `retention`.
2. **Archivage sur place** : colonne `archive_le` dans chaque table concernée, filtre dans toutes les lectures de chaque module, port de
   lecture des archives par module.
3. **Familles et disposition seulement**, archivage reporté à la réception du calendrier.

## Décision
**Option 1.**
- `retention.purger` (ADR 0015) devient `retention.archiver` / `retention.disposer` : mêmes garanties (liste blanche, tenant de la
  transaction exigé, lot borné, `SECURITY DEFINER`, aucun `DELETE` pour le rôle applicatif). Une catégorie sans durée d'archivage garde
  le comportement de la rétention (destruction directe), sauf les familles clinique et surveillance, qui sont toujours archivées.
- Les archives administratives et d'audit échues sont détruites par la tâche planifiée ; les archives cliniques et de surveillance ne le
  sont qu'au titre d'une **demande de disposition approuvée par une autre personne** (même règle que la destruction d'un tenant, ADR 0017).
- Chaque archivage, destruction et disposition est consigné au registre (opération, famille, catégorie, date limite, volume, acteur ou
  tâche), en ajout seul.

## Conséquences
- (+) Aucune lecture des modules n'est modifiée : une donnée archivée disparaît des écrans courants par construction.
- (+) Une seule fonction et un seul écran pour l'archive, quelle que soit la catégorie ; ajouter une catégorie = une branche de fonction.
- (−) L'archive n'est plus relationnelle (document JSON) : une restauration serait manuelle (non prévue en v1).
- (−) Les statistiques (taux, patients-jours) ne voient plus les séjours archivés : la durée active d'une catégorie clinique doit couvrir
  les périodes d'analyse (à rappeler à l'écran).
- (−) Le contenu archivé reste un renseignement de santé : RLS forcée sur `archive.document`, lecture par `retention.archives.lire`.

## Reprise dans VinaFoodService (27 novembre 2026)
La famille « surveillance » de la plateforme d'origine désigne, dans VinaFoodService, les données d'antibiogouvernance (alertes,
interventions, notes évolutives) : même règle d'archivage obligatoire et de disposition approuvée par une autre personne. Le
renommage de la valeur `FamilleConservation.SURVEILLANCE` relève du backend.
