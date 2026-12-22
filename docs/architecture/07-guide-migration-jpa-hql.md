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
| Filtre sur un champ d'un document `jsonb` (`doc ->> 'champ' = :x`) | Colonne calculée par la base (`GENERATED ALWAYS AS (…) STORED`), attribut `insertable = false, updatable = false` | Reprise automatique des lignes existantes ; une version antérieure qui n'écrit que le document ne la laisse pas en retard (VF-69) |
| `x::type`, `CAST(:p AS uuid)` | rien | Hibernate connaît le type par l'attribut comparé ou affecté, `null` compris |
| `LIMIT :n` | paramètre `Limit` de Spring Data | `Pageable` si la liste est paginée avec total |
| `FOR UPDATE SKIP LOCKED` | `@Lock(PESSIMISTIC_WRITE)` et `@QueryHints` de `ReservationFile` | Une seule racine dans le `from` : remplacer une jointure par `not exists`, sinon les deux tables sont verrouillées |
| `pg_advisory_xact_lock(hashtextextended(cle, 0))` | `VerrouTransactionnel.prendre(CleVerrou…)` | Garder le texte de la clé (déploiement progressif) |
| `UPDATE … WHERE version = :lue` | `update X x set … where … and x.revision.version = :lue` | `clearAutomatically = true` : la relecture qui nomme l'auteur du conflit doit voir la base, pas la session |
| `starts_with(x, :p)` (préfixe) | `x like :motif escape '!'`, motif = préfixe dont `!`, `%` et `_` sont échappés par `!`, suivi de `%` | Échapper `!` en premier. Sans échappement, `_` et `%` d'une valeur saisie deviennent des jokers (VF-66, famille du journal de configuration) |
| `EXISTS (SELECT 1 …)` | `existsBy…` dérivé | |
| Jointure entre tables sans association | `from A a join B b on b.locataireId = a.locataireId and b.id = a.bId` | Toujours joindre aussi sur le tenant |
| `(ARRAY_AGG(x ORDER BY d DESC) FILTER (WHERE c))[1]` (dernier d'un groupe, dans un agrégat) | sous-requête scalaire dans le `select` groupé : `(select e.x from E e where … e.g = m.g and c order by e.d desc, e.id desc limit 1)` | Corréler sur la colonne groupée ; `null` si aucune ligne ne répond (VF-72, dernier coût entrant) |
| `SUM(x) OVER (… ORDER BY d, id ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING)` | `sum(x) over (partition by … order by d, id) - x` | Exact si l'ordre est total (identifiant en dernier) : le cadre par défaut s'arrête à la ligne courante |
| `SIGN(x)::int` | `sign(x)` | Lire le résultat en `Number` |
| `EXISTS` d'un filtre quelconque | `select 1 … ` + `setMaxResults(1).getResultList().isEmpty()` | S'arrête à la première ligne, comme `EXISTS` |
| `id UUID DEFAULT gen_random_uuid()` non lu | identifiant tiré par `GenerateurIdentifiant`, puis `persist` | La valeur par défaut reste au schéma pour une version antérieure |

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
- **Registre à lignes partagées entre fonctions** (`locataire.locataire` : suspension, modules, fournisseur, destruction) : ne pas charger
  l'entité pour la modifier, la session réécrirait les colonnes des autres. Un `update` HQL par réglage, une projection par lecture.
- **Adaptateur déplacé en paquet de dialecte** : `@DialectePostgresql` seul ne traduit plus les erreurs de l'`EntityManager` en
  `DataAccessException` ; y joindre `@Repository`.
- **Fonction de la base qui supprime des lignes** (destruction d'un tenant) : vider la session (`clear`) après l'appel.
- **Suppression puis réinsertion d'une même clé** : suppression HQL avec `clearAutomatically = true`, puis `persist` ; sinon la session
  peut tenir encore la ligne supprimée et refuse la nouvelle.
- **Liste dans un `insert … values`** : Hibernate ne déduit pas le type d'un paramètre `List<UUID>` (`uuid[]` reçoit un `bytea`), alors
  qu'il le fait dans un `update … set`. Passer un `UUID[]`, ou écrire par `persist`.
- **Date facultative** : ni `cast(:du as LocalDate) is null` (`cannot cast type bytea to date` si elle est nulle), ni `:du is null`
  (`could not determine data type`, si elle ne l'est pas) ne passent sur PostgreSQL. Fournir toujours les deux bornes et écrire
  `between :du and :au` ; l'adaptateur remplace une borne absente par le premier ou le dernier jour représentable (0001, 9999).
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
- **Compteur `INSERT … ON CONFLICT DO UPDATE … RETURNING`** : `update … set n = n + 1` (verrou de la ligne), sinon `insert … on conflict
  do nothing` du premier rang, sinon (création simultanée perdue) un second `update` ; puis relire `n` dans la même transaction
  (VF-71, `NumerosCommandeRepositoryAdaptateur`).
- **Dernière ligne par groupe dans une jointure** (`JOIN LATERAL … ORDER BY rang DESC LIMIT 1`) : joindre avec
  `k.rang = (select max(d.rang) … corrélé)` dans le `on`, `left join` si la ligne peut manquer ; valable si `rang` est unique dans le
  groupe (clé primaire).
- **`bool_or(x is not null)`** : `count(x) > 0` en Java.
- **Insertions puis écriture HQL d'une autre table** : l'`update` HQL ne vide vers la base que les tables qu'il cite. Si un déclencheur
  de la base dépend de l'ordre (constat refusé après l'attestation), `flush` explicite avant l'`update`.
- **Entité insérée puis suivie en HQL dans la même transaction** : `detach` après le `flush` de l'insertion, `flush` puis `clear` après
  les `update` ; sinon une relecture rend l'entité périmée de la session.
- **Refus attendu d'une contrainte** (lot inconnu, prise déjà en cours) : `persist` puis `flush` **dans** le `try`. Hibernate 7 y lève
  directement sa `ConstraintViolationException` (sous-classe de `PersistenceException`, `getKind()` dit la nature de la contrainte),
  pas une `DataIntegrityViolationException` : Spring ne la traduit qu'à la sortie du `@Repository`. `ViolationUnicite.traduire` pour une unicité (VF-72).
- **`SELECT … FOR UPDATE` puis `UPDATE … WHERE etat = …`** : un seul `update` conditionnel ; 0 ligne écrite rend le refus. Il prend le
  même verrou et la seconde transaction réévalue la condition sur la version validée (VF-72, terminaison d'une prise).
- **Filtres facultatifs nombreux** (période, denrée, numéro) : ajouter au texte la clause fixe de chaque critère présent, et ne lier
  que ses paramètres ; aucun `cast(:p as …) is null`, aucune borne fictive (VF-72).
- **Compte des groupes retenus par un `having`** (lots en stock) : `select count(*) from (select l.id … group by l.id having …) x`,
  pas une sous-requête corrélée `(select sum(…) …) > 0` dans le `where`, que PostgreSQL exécute une fois par ligne (VF-72 : trois
  fois plus lent sur 2 000 lots).
- **Mesure** : une requête réécrite sur une table volumineuse repasse par `EXPLAIN` et par son tir JMeter (ENF-12).
- **Création d'une ligne par tenant en HQL avec colonnes JSON** (`retention.politique`) : `insert into X (cle, doc) values (:cle, '{}')
  on conflict (cle) do nothing` ; sur PostgreSQL, le littéral texte est accepté pour une colonne `jsonb` (VF-74 ; à éprouver sur un autre SGBD). Nommer les colonnes
  obligatoires avec la valeur de leur défaut, plutôt que de compter sur le défaut du schéma de chaque SGBD.
- **Contenu `jsonb` relu tel que la base le texte** (`contenu::text`) : attribut `String` en `@JdbcTypeCode(SqlTypes.JSON)`, rendu à
  l'identique (forme normalisée de la base, VF-74). Une liste qui n'en a pas besoin le projette sans lui (`select new`).

## 3 bis. Migrer ou déplacer en dialecte (lot 5, VF-74)

On **migre** en HQL quand la requête ne cite que des tables mappées et que le rôle applicatif a les droits de ce qu'elle fait. On
**déplace** l'adaptateur, tel quel, dans `<module>.infrastructure.….dialecte.<sgbd>.adaptateur`, derrière son port existant, quand
elle :

- lit le **catalogue** du SGBD (`pg_class`, `pg_policy`, `pg_roles` : attestation d'isolement) ;
- **parcourt des tables que le code ne connaît pas** (export du tenant, destruction d'un tenant) : HQL ne connaît que les entités ;
- **compte sur la RLS au lieu de filtrer** (`SELECT * FROM t` de l'export) ;
- appelle une **fonction de la base qui écrit avec d'autres droits** (`SECURITY DEFINER` : archivage, disposition, purge ; le rôle
  applicatif n'a aucun `DELETE`). Un `select f()` qui modifie des lignes est refusé par SQL Server et Oracle : ce n'est pas du HQL
  portable, même écrit par `function(…)`.

Règles du déplacement : nom `…<Sgbd>Adaptateur`, `@Dialecte<Sgbd>` (jamais une condition du code), `@Repository` en plus si
l'adaptateur passe par l'`EntityManager` ; paquet ajouté **nommément** à `AccesAuxDonneesTest` ; un essai de contexte vérifie qu'un
autre SGBD ne reçoit pas l'adaptateur (`ChoixDuDialecteCapacitesSgbdTest`). Le texte SQL qui n'a qu'un appelant entre dans l'adaptateur
(`CatalogueExportSql` supprimée) : une classe `…Sql` doit résider dans `persistance.sql`, hors du dialecte. Un second SGBD écrit son
propre adaptateur et ses fonctions (ADR 0189 §4) ; l'écriture des fichiers (`EntreeEmpreinte`, `Csv`) reste commune.

## 4. Ajouter un SGBD

1. Vérifier qu'il offre une isolation par ligne tenue par la base (ADR 0189 §3) ; sinon, ne pas aller plus loin sans ADR.
2. Écrire son annotation (`@Dialecte…`) et trois adaptateurs (portées, verrou), puis ceux du lot 5 (effacement d'un tenant,
   archivage, destruction, inspection du catalogue, export), dans des paquets `…dialecte.<sgbd>.adaptateur` à ajouter à
   `AccesAuxDonneesTest`.
3. Exécuter `PorteeLocataireContrat`, `VerrouTransactionnelContrat` et les contrats des modules contre un conteneur de ce SGBD.
4. Écrire son changelog maître (ADR 0189 §4) et les fonctions du lot 5.
