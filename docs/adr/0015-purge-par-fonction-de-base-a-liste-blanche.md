# ADR 0015 — Rétention : purge par une fonction de base à liste blanche, registre en ajout seul

- **Statut :** Accepté · **Date :** 2026-11-12

## Contexte
La conservation demande une rétention configurable par catégorie et une purge vérifiable. Le rôle applicatif soumis à la RLS n'a
volontairement aucun `DELETE` sur les traces et journaux (ADR 0004, ADR 0013) : une injection ou une erreur de code ne peut rien
détruire. Les durées dépendent des politiques du client, non fournies.

## Options
1. **Accorder `DELETE` au rôle applicatif** sur les tables concernées. Simple, mais tout code du module pourrait détruire n'importe
   quelle ligne du tenant ; la garantie « ajout seul » des journaux de preuve disparaît.
2. **Purge hors application** (tâche `pg_cron`, script d'exploitation). Contourne la RLS et les politiques du tenant, échappe aux
   tests de l'application et au registre.
3. **Partitionnement par période et `DROP PARTITION`.** Efficace en volume, mais la durée varie par tenant dans une table partagée.
4. **Fonction `SECURITY DEFINER` appartenant au propriétaire du schéma**, seule à détruire, appelée par l'application.

## Décision
Option 4. `retention.purger(categorie, locataire, avant, limite)` :
- **liste blanche** : chaque catégorie correspond à une requête écrite dans la fonction (aucun SQL dynamique) ; une catégorie inconnue
  lève une erreur ;
- refuse un tenant différent de `app.locataire_id` de la transaction (la RLS reste la référence) et une limite hors 1–5 000 ;
- détruit au plus `limite` lignes antérieures à `avant` et rend leur nombre ; seuls les états terminés sont visés (trace traitée ou
  sans effet, notification envoyée ou en échec).
Le rôle applicatif reçoit seulement `EXECUTE` sur la fonction. L'application consigne chaque purge non vide dans
`retention.purge` (ajout seul : `SELECT, INSERT`). Aucune durée par défaut : sans politique, aucune purge.

## Conséquences
- **Positives :** le pouvoir de détruire est concentré, testable et borné ; les tables gardent leur garantie « ajout seul » ;
  le registre prouve chaque destruction.
- **Négatives :** toute nouvelle catégorie exige un changeset qui remplace la fonction (revue obligatoire) ; la purge par lots
  peut prendre plusieurs passages sur un gros arriéré.
- **Vérification :** `PurgeAdaptateurTest` (lignes antidatées, états conservés, autre tenant intact, catégorie inconnue refusée).
