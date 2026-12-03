# Socle BDD — tenant, profils et API réelle

> Vérifie la chaîne BDD elle-même : un tenant neuf par scénario, des profils dont les permissions viennent d'un rôle du tenant
> (MT-07), l'API complète sur PostgreSQL réel. Jeux de données : [`profils.json`](../resources/donnees/profils.json),
> [`tenant-reference.json`](../resources/donnees/tenant-reference.json).

```gherkin
# language: fr
Fonctionnalité: Socle des scénarios BDD

  Scénario: La session d'un utilisateur d'un tenant inscrit est servie
    Étant donné un tenant inscrit
    Quand « gestionnaire de contrats » consulte « /api/v1/configuration/session »
    Alors la réponse a le statut 200

  Scénario: Le tenant de référence est configuré par l'API
    Étant donné le tenant de référence configuré par la pilote
    Quand « pilote » consulte « /api/v1/installations »
    Alors la réponse a le statut 200
    Et le champ « $.length() » vaut « 2 »

  Scénario: Une requête sans jeton est refusée
    Quand « sans jeton » consulte « /api/v1/installations »
    Alors la réponse a le statut 401
```
