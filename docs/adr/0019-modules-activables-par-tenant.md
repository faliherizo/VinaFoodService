# ADR 0019 — Modules activables par tenant : retrait des permissions à la résolution

- **Statut :** Accepté · **Date :** 2026-11-17

## Contexte
L'éditeur doit n'ouvrir à un tenant que les modules souscrits. Les routes sont protégées par des permissions déclarées par
chaque module (ADR 0007) et résolues côté serveur à chaque requête ; les menus du client se composent à partir de ces mêmes
permissions. La portée plateforme ne voit que le registre des tenants (ADR 0011).

## Options
1. **Garde par module dans chaque contrôleur** (annotation, intercepteur). Vingt modules à modifier ; un oubli ouvre le module.
2. **Filtre HTTP par préfixe de route.** Couplé aux chemins ; ne masque pas les menus ; contournable par une route mal préfixée.
3. **Retrait des permissions du module à la résolution**, dans le convertisseur de jeton commun : un module désactivé n'a plus
   aucune permission pour le tenant, donc aucune route (refus par défaut) ni aucun menu.

## Décision
Option 3.
- Le catalogue des modules est **déduit du code** : chaque `ReglesAcces` appartient au module de son paquet et déclare ses permissions.
- Le socle (modules jamais désactivables) et les dépendances entre modules sont des **données de configuration**
  (`vinafood.modules.socle`, `vinafood.modules.dependances`), validées à la modification.
- L'état est la colonne `modules_inactifs` du registre des tenants (aucune nouvelle table en portée plateforme), lue à chaque requête
  dans la portée du tenant, comme son statut actif.

## Conséquences
- **Positives :** un seul point d'application, valable pour tout module présent et futur ; les menus suivent sans code client ;
  données conservées ; réactivation immédiate (aucun cache).
- **Négatives :** une lecture de plus par requête (indexée par clé primaire) ; une permission partagée entre deux modules serait
  retirée avec l'un d'eux : chaque permission appartient à un seul module (vérifié au démarrage).
