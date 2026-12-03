# ADR 0016 — Export de portabilité : lecture générique du catalogue de la base sous la RLS du tenant

- **Statut :** Accepté · **Date :** 2026-11-12

## Contexte
Le Contrat exige de remettre **tout** renseignement d'un tenant, à la demande, dans un format ouvert. Les données sont réparties dans une
vingtaine de schémas (un par module) ; chaque story en ajoute. La règle 5 interdit à un module de lire les tables d'un autre.

## Options
1. **Un contributeur d'export par module** (port publié, registre de contributeurs). Respecte l'isolation, mais chaque module doit
   écrire et tester son export ; une table oubliée manque à l'archive sans que rien ne le signale.
2. **`pg_dump` par l'exploitation, filtré par tenant.** Hors application : pas de motif, pas de consignation, format propre à
   PostgreSQL, filtrage par tenant non natif.
3. **Lecture générique du catalogue** (`information_schema`) : toute table portant `locataire_id` est lue sous la RLS du tenant, avec
   le rôle applicatif, dans une transaction en lecture seule ; exclusions énumérées et motivées.

## Décision
Option 3, dans le module `portabilite`, à titre d'**exception documentée à la règle 5** : la lecture est une copie de sauvegarde, sans
interprétation métier, en lecture seule, et la RLS forcée garantit qu'aucune ligne d'un autre tenant n'est lue. Seule exception de
contenu : `patient.identifiant_patient`, remplacée par les valeurs **en clair** fournies par le port publié `IdentifiantsEnClair` du
module `patient` (seul détenteur des clés, ADR 0006) ; la valeur chiffrée et l'empreinte ne sortent jamais. Les noms de tables viennent
du catalogue, validés et cités. Un test d'intégration exige que **toute** table à `locataire_id` soit exportée ou exclue nommément.

## Conséquences
- **Positives :** une nouvelle table est exportée sans code ; l'archive est complète par construction ; un seul point à auditer.
- **Négatives :** le format suit le schéma physique (documenté par le manifeste et l'OpenAPI des modules) ; un tenant volumineux
  produit une archive longue, envoyée en flux (aucune copie en mémoire) ; l'exception à la règle 5 est circonscrite au paquet
  `portabilite.infrastructure` et vérifiée par revue.
