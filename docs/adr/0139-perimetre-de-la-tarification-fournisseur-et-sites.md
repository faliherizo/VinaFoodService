# ADR 0139 — Périmètre de la tarification : fournisseur rattaché et sites

- **Statut :** Accepté · **Date :** 2026-12-04 · **Story :** VF-03b · **Exigences :** EF-09, EF-52, ENF-11, ENF-24
- **Amende :** [ADR 0107](0107-portee-d-organisation-restriction-des-permissions-effectives.md) (portée d'organisation),
  [ADR 0112](0112-prix-en-ajout-seul-listes-chargees-et-quarantaine.md) (portée en échec fermé de la tarification)

## Contexte
VF-03 ferme la tarification à tout utilisateur dont la permission ne vaut pas sur tout le tenant. Les permissions effectives
(ADR 0107) d'un utilisateur rattaché à un fournisseur ne valent sur aucun site : rien ne permet de distinguer un fournisseur
d'un utilisateur sans aucune portée. Les prix n'ont pas de site : ils appartiennent à un fournisseur, et les sites ne s'y
rattachent que par les contrats d'approvisionnement.

## Options
1. Un port de l'organisation de l'utilisateur publié par `identite`, appelé par chaque module qui en a besoin (une lecture de
   plus par requête et par module).
2. **Porter le fournisseur rattaché dans les permissions effectives**, résolues une fois par requête par `identite`
   (`PermissionsEffectivesVue.fournisseur`), et le publier par `PorteeUtilisateur.fournisseurRattache()`.
3. Une permission dédiée au fournisseur (`tarification.charger-les-siennes`) : elle ne dit pas *quel* fournisseur.

Pour les sites :
- (a) une colonne `site_id` sur les listes de prix : faux, une liste vaut pour tous les sites du fournisseur ;
- (b) **les fournisseurs des contrats non échus qui desservent un des sites**, calculés à la lecture.

## Décision
**Option 2 et (b).** La tarification résout un **périmètre** par permission : tout le tenant, le fournisseur rattaché, ou des
sites ; aucun ⇒ 403 (échec fermé inchangé). Les lectures se filtrent en base selon ce périmètre ; une ressource hors
périmètre rend 404. Les écritures de la conseillère exigent tout le tenant ; le chargement est ouvert au fournisseur pour lui
seul.

## Conséquences
- (+) Aucune requête de plus pour les utilisateurs du donneur d'ordre ; une lecture de la nature de l'organisation pour un
  utilisateur rattaché (clé primaire).
- (+) Le fournisseur rattaché est disponible à tous les modules (VF-09 commandes, VF-28 échanges) par le même port.
- (−) Le périmètre d'un chef de site dépend des contrats : un contrat échu retire ses prix de la vue du site, ce qui est voulu.
- (−) La règle « tout port de lecture d'un module à sites reçoit la portée » (ADR 0107) reste à rendre exécutable.
