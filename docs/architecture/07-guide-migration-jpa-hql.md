# Guide de migration vers JPA et HQL

Tiré de la migration du module `organisation` (VF-63). Règle et motifs : [ADR 0189](../adr/0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md).
Liste des classes à migrer : `backend/src/test/resources/architecture/acces-sgbd-a-migrer.txt`.

## 1. Marche à suivre

1. **Filet d'abord.** Le contrat du port (`…Contrat`) est vert contre l'adaptateur actuel. Une lecture sans essai d'intégration en
   reçoit un avant d'être réécrite (cas de `PrestatairesSites` : aucun).
2. **Entité** `…Jpa` par table : clé `@IdClass` `(locataireId, id)`, colonnes groupées en records `@Embeddable` (4 paramètres au plus),
   références par UUID. **Aucune association** : pas de chargement par ligne, pas de cascade.
3. **Dépôt** `…Depot extends Repository<…>` (pas `JpaRepository` : n'exposer que l'utile). Chaque requête porte `locataireId` ; la RLS
   reste le second rideau.
4. **Adaptateur** : `portee.appliquer(…)` d'abord ; insertion par `persist` puis `flush` ; violation d'unicité par
   `ViolationUnicite.traduire`.
5. **Mappeur** : une règle du domaine s'y appelle (`PeriodeActivite.estActiveLe`), elle ne se réécrit pas en HQL si la requête n'en a
   pas besoin pour filtrer.
6. Supprimer la classe `…Sql`, retirer les lignes de la liste, jouer `-Parchitecture`, le contrat, les essais du module et ses
   scénarios BDD.
7. **Compter les requêtes** des listes (`Statistics.getPrepareStatementCount`, voir `PrestatairesSitesAdaptateurTest`).

## 2. Conversions

| PostgreSQL | HQL | Remarque |
|---|---|---|
| `INSERT … ON CONFLICT (k) DO NOTHING` | `insert into X (k, …) values (:k, …) on conflict (k) do nothing` | `@Modifying`, retour `int` : 0 si la ligne existait. Citer les attributs, pas les colonnes |
| `… DO UPDATE SET a = EXCLUDED.a` | `… on conflict (k) do update set a = excluded.a` | `where` possible après `set` |
| `now()` | `instant` | Heure de la **base** ; un instant métier vient de `Horloge`, en paramètre |
| `INSERT … RETURNING n` (numérotation) | `VerrouTransactionnel`, puis `select max(n)`, ou ligne de compteur lue en `PESSIMISTIC_WRITE` | `RETURNING` n'existe pas en HQL |
| `DISTINCT ON (g) … ORDER BY g, d DESC` | `from (select …, row_number() over (partition by g order by d desc, id) as rang from …) r where r.rang = 1` | Terminer l'ordre par l'identifiant : sinon l'égalité est tranchée au hasard. Chaque colonne de la sous-requête a un alias |
| `sum(x) FILTER (WHERE c)` | `sum(case when c then x end)` ; `count(case when c then 1 end)` | `coalesce(…, 0)` si aucun cas ne répond. HQL accepte aussi `filter (where …)` |
| `x = ANY(:liste)` , `unnest(:liste)` | `x in (:liste)` | Liste vide : rendre vide avant la requête. Grande liste : découper (limites de paramètres très basses sur certains SGBD) |
| `(a, b) IN (unnest(:as), unnest(:bs))` | Lire sur `a in (:as)` et filtrer les couples en Java, ou table de travail | À étudier au cas par cas |
| Colonne `uuid[]` | Aujourd'hui `@JdbcTypeCode(SqlTypes.ARRAY)` | Lecture et écriture portées par Hibernate ; chercher **dans** un tableau ne l'est pas : préférer une table fille (nouveau changeset) |
| Colonne `jsonb` | `@JdbcTypeCode(SqlTypes.JSON)` sur un `String` ou un record | Portable si le document est lu entier. Filtrer sur un champ : le sortir en colonne |
| `x::type`, `CAST(:p AS uuid)` | rien | Hibernate connaît le type par l'attribut comparé ou affecté, `null` compris |
| `LIMIT :n` | paramètre `Limit` de Spring Data | `Pageable` si la liste est paginée avec total |
| `FOR UPDATE SKIP LOCKED` | `@Lock(PESSIMISTIC_WRITE)` et `@QueryHints` de `ReservationFile` | Une seule racine dans le `from` : remplacer une jointure par `not exists`, sinon les deux tables sont verrouillées |
| `pg_advisory_xact_lock(hashtextextended(cle, 0))` | `VerrouTransactionnel.prendre(CleVerrou…)` | Garder le texte de la clé (déploiement progressif) |
| `UPDATE … WHERE version = :lue` | `update X x set … where … and x.revision.version = :lue` | `clearAutomatically = true` : la relecture qui nomme l'auteur du conflit doit voir la base, pas la session |
| `EXISTS (SELECT 1 …)` | `existsBy…` dérivé | |
| Jointure entre tables sans association | `from A a join B b on b.locataireId = a.locataireId and b.id = a.bId` | Toujours joindre aussi sur le tenant |

## 3. Pièges

- **`save()` d'une entité à clé fournie** fait un `merge`, donc un `select` de trop, et remplace en silence une ligne existante : écrire
  par `EntityManager.persist`.
- **Colonnes à valeur par défaut** (`cree_le`) : ne pas les mapper, ou `insertable = false` ; sinon Hibernate insère `null`.
- **Droits par colonne** : si le rôle applicatif n'a que `UPDATE (fin, modifie_le)`, une entité modifiée en session réécrit **toutes**
  ses colonnes et échoue. Employer un `update` HQL qui ne cite que les colonnes permises.
- **Record `@Embeddable` dont toutes les colonnes sont nulles** : Hibernate rend `null`, pas un record vide. Y placer une colonne
  obligatoire.
- **Vue à champ `Optional`** : non constructible par `select new`. Passer par une entité ou un `…Enregistrement`, puis le mappeur.
- **`JdbcClient` et session** : `JdbcClient` ne déclenche pas le `flush`. Tant qu'un module mélange les deux, appeler `flush` avant une
  lecture JDBC.
- **Paramètres nombreux** : passer l'entité et lire ses champs par SpEL (`:#{#site.revision().version()}`), quatre paramètres au plus.
- **Filtre facultatif** (`:nom is null or lower(x.nom) = lower(:nom)`) : un paramètre nul passé seulement à une fonction n'a pas de type ;
  PostgreSQL refuse (`lower(bytea)`), parfois selon la requête jouée avant. Écrire `cast(:nom as String)` à chaque emploi.
- **« Insérer ou remplacer » qui change l'identifiant** : `do update set` ne doit pas viser l'attribut `@Id`. Prendre pour `@Id` la clé
  du conflit (VF-67 : le lien de réinitialisation est identifié par la personne, non par son empreinte).
- **Requête native et `flush`** : elle vidait toute la session vers la base avant de s'exécuter ; une écriture HQL n'y envoie que les
  tables qu'elle cite. Une ligne parente encore en attente ferait échouer la clé étrangère : `@Modifying(flushAutomatically = true)`.
- **Unicité par index d'expression** (`coalesce(…)`) : HQL ne peut pas la citer ; `on conflict do nothing` sans cible, à éprouver sur
  chaque SGBD.
- **Tranche à décalage quelconque** (SCIM `startIndex`) : `limit :n offset :d` en HQL ; `Pageable` ne sait que des multiples de la taille.
- **Ordre des textes et des UUID** : il dépend du SGBD et de sa collation. Un essai ne suppose pas l'ordre des UUID.
- **Lectures après un verrou** : elles supposent `READ COMMITTED`. Ne pas élever l'isolation d'une transaction qui prend un
  `VerrouTransactionnel`.
- **Insertion en HQL** : elle ne connaît que les attributs mappés. Une colonne `NOT NULL` sans valeur par défaut que l'entité ne lisait
  pas (`recette.photo.ajoutee_par`) doit être mappée avant de retirer l'`INSERT` natif.
- **Rang par groupe** : la sous-requête du `from` ne rend pas une entité. Nommer chaque colonne utile et construire la vue par
  `select new` (`SurplusDepot.utilisablesDesSites`), plutôt que relire l'entité par une seconde jointure.
- **Suppression bornée** : `delete … where id in (select … order by … limit :borne)` ; ni `delete` ni `update` n'acceptent `limit`.
- **Deux agrégats d'une même ligne** : une sous-requête par agrégat dans le `select new`, jamais deux jointures, qui se multiplient. Une
  somme sans ligne rend `null` : la remplacer par zéro en Java, à la construction de la vue.
- **`sum` d'un entier** rend un `Long`.
- **`split_part` et valeur composée** (« type:nature:site|jour|… ») : `substring(x.cle, locate('|', x.cle) + 1, 10)`. Portable, mais plus
  lent qu'une colonne sur une grande table (VF-70 : environ deux fois).
- **Remplacer en bloc puis réinsérer sous la même clé** : si la ligne a été lue dans la transaction, `persist` échoue. L'effacement HQL
  porte `clearAutomatically = true`.
- **Mesure** : une requête réécrite sur une table volumineuse repasse par `EXPLAIN` et par son tir JMeter (ENF-12).

## 4. Ajouter un SGBD

1. Vérifier qu'il offre une isolation par ligne tenue par la base (ADR 0189 §3) ; sinon, ne pas aller plus loin sans ADR.
2. Écrire son annotation (`@Dialecte…`) et trois adaptateurs, dans des paquets `…dialecte.<sgbd>.adaptateur` à ajouter à
   `AccesAuxDonneesTest`.
3. Exécuter `PorteeLocataireContrat`, `VerrouTransactionnelContrat` et les contrats des modules contre un conteneur de ce SGBD.
4. Écrire son changelog maître (ADR 0189 §4) et les fonctions du lot 5.
