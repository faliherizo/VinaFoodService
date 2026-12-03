# ADR 0013 — Journal de configuration : interception déclarative des commandes, chaîne d'empreintes par tenant

- **Statut :** Accepté · **Date :** 2026-11-12

## Contexte
La traçabilité de la configuration exige que toute modification de la configuration d'un tenant soit tracée de façon inaltérable,
versionnée et exportable. Une trentaine de gestionnaires de commande, répartis dans onze modules, modifient la configuration ;
ils ne publient aucun événement commun. La couche application n'importe aucun cadriciel (règle 3) et la transaction est portée
par les adaptateurs (ou par `UniteDeTravail`, ADR 0012).

## Options
1. **Événement publié par chaque gestionnaire** (`ConfigurationModifiee`). Explicite, mais modifie le corps et les tests de
   chaque gestionnaire ; un oubli passe inaperçu ; la transaction commune reste à construire.
2. **Déclencheurs PostgreSQL** sur chaque table de configuration. Capte aussi les écritures hors application, mais ignore
   l'intention (la commande), demande l'acteur en variable de session et autant de déclencheurs que de tables (une trentaine).
3. **Hibernate Envers.** Ne couvre que les modules en JPA (les modules `JdbcClient` resteraient muets) ; historise des lignes, pas
   des actions.
4. **Annotation `@ModificationConfiguration` sur le gestionnaire, aspect transactionnel en infrastructure du module `audit`.**

## Décision
Option 4. L'annotation (`commun.application.annotation`, sans cadriciel) déclare le **domaine** de la commande et, si la
commande ne rend pas l'identifiant, l'**accesseur** qui désigne l'objet. L'aspect (Spring AOP, AspectJ 1.9.25) :
1. ouvre une transaction (`TransactionTemplate`, propagation `REQUIRED`) dans laquelle les adaptateurs du module se joignent ;
2. exécute la commande ; en cas d'exception, rien n'est écrit et tout est annulé ;
3. sérialise la commande en JSON (sans tenant ni acteur), détermine l'objet et écrit l'entrée par le port `JournalConfiguration`,
   qui verrouille la tête de chaîne du tenant, calcule la version de l'objet et l'empreinte `SHA-256(précédente ‖ champs)`.

Le rôle applicatif n'a ni `UPDATE` ni `DELETE` sur les entrées ; la vérification recalcule la chaîne. Un test d'architecture
fixe la liste des gestionnaires annotés et interdit l'annotation dans les modules cliniques (aucun renseignement de santé).

## Conséquences
- (+) Une ligne par gestionnaire ; une commande de configuration ajoutée sans annotation fait échouer le test de la liste.
- (+) Modification et trace sont atomiques (vérifié sur PostgreSQL réel) ; la chaîne rend toute retouche détectable.
- (−) Comportement implicite (aspect) : documenté ici et dans le guide DDD ; les tests unitaires des gestionnaires ne voient pas
  le journal, couvert par les tests de l'aspect et d'intégration.
- (−) La tête de chaîne sérialise les écritures de configuration d'un même tenant (faible débit attendu ; mesuré par `mt05.jmx`).
- (−) La dépendance `aspectjweaver` entre au classpath (version gérée par Spring Boot).
