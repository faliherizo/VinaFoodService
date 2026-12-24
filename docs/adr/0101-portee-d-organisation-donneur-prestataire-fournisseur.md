# ADR 0101 — Portée d'organisation : donneur d'ordre, prestataire, fournisseur

- **Statut :** Accepté, amendé par [ADR 0107](0107-portee-d-organisation-restriction-des-permissions-effectives.md) · **Date :** 2026-12-03 · **Story :** VF-01 · **Exigences :** EF-52, ENF-11, ENF-24

## Contexte
Dans un même tenant, trois populations se partagent les données :
- le donneur d'ordre (le client) ;
- les **prestataires** de services alimentaires (chefs, gérants), chacun affecté à des sites ;
- les **fournisseurs** de denrées.

Un prestataire ne doit voir que ses sites. Un fournisseur ne doit voir que ses articles, ses prix et ses commandes. Les
permissions (ADR 0007) disent **quoi** faire ; elles ne disent pas **sur quoi**.

## Options
1. Un tenant par prestataire : la donnée du donneur d'ordre est éclatée, et toute consolidation devient impossible.
2. Des rôles par site, c'est-à-dire une explosion du nombre de rôles.
3. **Une portée d'organisation** portée par l'utilisateur, en plus de ses permissions.

## Décision
**Option 3.**
- **Rattachement** : chaque utilisateur est rattaché au donneur d'ordre ou à une organisation partenaire (`PRESTATAIRE` ou
  `FOURNISSEUR`, valeur du domaine).
- **Résolution** : la portée est **résolue côté serveur** à chaque requête, comme les permissions (jamais lue du jeton) :
  `PorteeUtilisateur` expose les sites autorisés (affectations du prestataire, à la date) et le fournisseur.
- **Application** : chaque port de lecture des modules métier reçoit la portée et filtre. Un élément hors portée rend **404**,
  comme un autre tenant.
- **Défense en profondeur** : une politique RLS supplémentaire (`app.sites`), posée par `PorteeLocataire`, protège les tables à
  `site_id`.

## Conséquences
- (+) Une seule base de données par donneur d'ordre ; une consolidation complète pour lui et un cloisonnement strict pour les
  partenaires.
- (−) Chaque port de lecture doit prendre la portée en compte. Un test d'architecture l'exige, et la suite d'intrusion vérifie
  chaque route **par population**.

## Note du 2026-12-23 (VF-85)
Le « Rattachement » au donneur d'ordre n'est plus l'absence d'organisation partenaire : c'est une appartenance **positive**, datée,
au donneur d'ordre ; sans appartenance en vigueur, aucune permission. Voir l'[ADR 0201](0201-donneur-d-ordre-rattache-positivement-appartenance-datee.md),
qui complète cette décision sans la réécrire.
