# ADR 0150 — Accusés d'alerte en ajout seul : vue, ou traitée avec un motif

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-14](../stories/VF-14.md) · **Exigence :** EF-47
- **S'appuie sur :** [ADR 0149](0149-alertes-metier-calculees-a-la-lecture-registre-de-sources.md) (alertes calculées à la lecture),
  [ADR 0004](0004-multi-locataire-base-partagee-rls.md) (multi-tenant, RLS)

## Contexte

Les alertes ne sont pas stockées (ADR 0149). La maquette 01 attend pourtant un état « nouvelle / vue / traitée » dans la liste,
et le brief une mise en sourdine motivée. Il faut retenir ce que l'équipe a fait d'une alerte sans la matérialiser.

## Options

- (a) un drapeau sur une alerte matérialisée ;
- (b) **un journal d'accusés en ajout seul**, lié à l'alerte par sa clé stable, le dernier faisant foi ;
- (c) une mise en sourdine par type et par site pour une durée.

## Décision

Option **(b)**.

- Table `pilotage.accuse_alerte` (`locataire_id`, `id`, `cle`, `site_id`, `etat` ∈ {`VUE`, `TRAITEE`}, `motif`, `accuse_par`,
  `accuse_le`) : RLS forcée ; seuls `SELECT` et `INSERT` sont accordés au rôle applicatif ; un motif est exigé pour `TRAITEE`
  (contrainte et domaine, 500 caractères au plus).
- L'état d'une alerte est celui de son dernier accusé (`DISTINCT ON (cle)`), `NOUVELLE` sans accusé. Une alerte traitée quitte la
  liste par défaut (filtre « nouvelles et vues ») et le compte de l'indicateur ; le filtre `etat=TRAITEE` la retrouve.
- `POST /api/v1/pilotage/alertes/accuses` exige que la clé désigne une alerte **lisible aujourd'hui** au site donné (404 sinon) :
  on n'accuse pas une alerte hors portée ni une clé inventée.
- La clé change avec la cause (nouvelle échéance, nouveau compte) : un accusé ne fait pas taire une cause nouvelle.

## Conséquences

- L'historique des accusés est intégral et auditable ; aucun accusé n'est modifié ni supprimé.
- L'état est lu en une requête bornée (≤ 20 000 clés).
- Les accusés ne sont pas encore inclus dans la destruction d'un tenant ni dans la portabilité (comme les autres tables du
  `pilotage` créées par VF-14) : point ouvert de la story.

## Options écartées

- **(a)** suppose des alertes matérialisées (écarté par l'ADR 0149).
- **(c)** taire un type entier pour une durée masquerait des causes nouvelles et graves ; l'activation par type (paramètres) suffit
  à qui veut taire un genre d'alerte.
