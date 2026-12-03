# ADR 0037 — Un rôle est attribué par une autre personne

- **Statut :** Accepté (option A retenue le 25 novembre 2026) · **Complète :** [ADR 0007](0007-permissions-codees-roles-configurables.md) · **Écart :** E-01

## Contexte
Les essais de pénétration ont montré qu'un administrateur des accès (`identite.administrer`) pouvait s'attribuer un rôle portant
`patient.identifiant.demasquer`. Aucune règle ne regardait la personne qui attribue.
L'administrateur initial d'un tenant ne détient que `identite.lire` et `identite.administrer`, sans accès clinique.

## Options
1. **Interdire de s'attribuer un rôle à soi-même**, sauf au démarrage du tenant.
2. N'attribuer que des permissions que l'on détient, avec exception pour l'administrateur initial : oblige à donner aux
   administrateurs des accès tous les droits cliniques qu'ils distribuent, donc davantage de droits.
3. Double approbation des rôles sensibles : la plus sûre ; elle exige de qualifier les permissions sensibles et un circuit d'approbation.

## Décision
**Option 1.** Exception de démarrage : l'administrateur initial désigné par l'éditeur, tant qu'il est le seul utilisateur actif du
tenant, peut s'attribuer un rôle ; sans elle, aucun tenant ne pourrait être configuré.

## Conséquences
- `PolitiqueAttribution` (domaine) refuse avec `identite.attribution.auto-attribution` (422) ; toute attribution reste journalisée
  (ADR 0013).
- Le premier administrateur d'un tenant qui inscrit un collègue a ensuite besoin d'un second administrateur pour ses propres rôles.
- Risque accepté : deux administrateurs complices peuvent se doter mutuellement de droits, et un administrateur initial peut
  désactiver les autres comptes pour redevenir seul. Les deux gestes laissent une trace au journal. L'option 3 reste possible ensuite.
