# Normes de développement — Vina

Ces normes déclinent pour ce dépôt les standards d'ingénierie de l'équipe. Elles s'appliquent à **tout le code de la solution, sans exception** : `backend/` (Java), `frontend/` (React/TypeScript), `e2e/` (Playwright), scripts compris — code de production **et** code de test. Elles sont **outillées** : chaque règle cite l'outil qui la fait respecter ; une règle marquée « revue » se vérifie en revue de code (sous-agent `gardien-architecture` et relecture humaine), avec la case correspondante cochée dans la demande de fusion. Le code existant qui ne les respecte pas est une dette à corriger, pas un précédent.

---

## 1. Architecture

| Règle | Outil |
|---|---|
| Dépendances vers l'intérieur : `api → application → domaine`, `infrastructure → application → domaine` | ArchUnit `ArchitectureTest` |
| Domaine sans Spring/Jackson/JDBC/Jakarta | ArchUnit |
| Isolation des modules (pas d'accès aux classes ni aux tables d'un autre module) | ArchUnit (classes) · un schéma PostgreSQL par module, droits SQL par schéma (tables) |
| **Une responsabilité = un paquet** : catalogue du [guide](../architecture/06-guide-ddd-clean-cqrs.md) ; suffixe ⇄ paquet dans les deux sens ; nature des types par paquet (ports = interfaces, dto/vue/commande/requete = records) | ArchUnit `ResidenceTest` · eslint-plugin-boundaries |
| Frontières client (`domaine`, `application`, `infrastructure`, `ui`, `app`) | eslint-plugin-boundaries |
| Pas de cycle | ArchUnit `slices().should().beFreeOfCycles()` · eslint `import/no-cycle` |

Détail et justification : [architecture](../architecture/02-architecture-logicielle.md), ADR [0002](../adr/0002-ddd-clean-architecture-paquets.md), [0003](../adr/0003-cqrs-sans-event-sourcing.md).

### Où va ma classe ?

**Une responsabilité = un paquet** (ADR 0025). Le catalogue complet — responsabilité, contenu exclusif, nommage, exemple, pour Java et React — est dans le **[guide d'architecture](../architecture/06-guide-ddd-clean-cqrs.md)**. Résumé Java :

| Je crée… | Paquet | Suffixe |
|---|---|---|
| Un agrégat ou une entité | `domaine.entite` | nom métier |
| Un objet valeur | `domaine.valeur` | nom métier |
| Un événement | `domaine.evenement` | participe passé |
| Une exception métier | `domaine.exception` | nom de la situation |
| Une règle sans état multi-agrégats | `domaine.service` | nom métier |
| Une règle interchangeable (stratégie) | `domaine.politique` | `Politique…` |
| Une création complexe | `domaine.fabrique` | `…Fabrique` |
| Le port de sauvegarde d'un agrégat | `domaine.port` | `…Repository` |
| Une intention d'écriture | `application.commande` | `…Commande` |
| Son exécution | `application.commande.gestionnaire` | `…Gestionnaire` |
| Une intention de lecture | `application.requete` | `…Requete` |
| Son exécution | `application.requete.gestionnaire` | `…Gestionnaire` |
| Un modèle de lecture | `application.vue` | `…Vue` |
| Des critères, un tri, un curseur | `application.critere` | `Criteres…`, `ChampTri…`, `Curseur…` |
| Une validation | `application.validator` | `…Validator`, `…Validee` |
| Un port sortant | `application.port` | `…Lecture`, `Passerelle…` |
| Un adaptateur de persistance | `infrastructure.persistance.adaptateur` | `…Adaptateur` |
| Une forme persistée | `infrastructure.persistance.enregistrement` | `…Enregistrement` |
| Une conversion persistance | `infrastructure.persistance.mappeur` | `…Mappeur` |
| Une entité JPA | `infrastructure.persistance.jpa` | `…Jpa` |
| Un dépôt Spring Data (HQL) | `infrastructure.persistance.depot` | `…Depot` |
| Le code propre à un SGBD (`commun` seulement) | `infrastructure.<capacité>.dialecte.<sgbd>.adaptateur` | `…<Sgbd>Adaptateur` |
| Un adaptateur externe | `infrastructure.<externe>.{client, dto, mappeur, adaptateur}` | `…Client`, `…Mappeur`, `…Adaptateur` |
| Des règles d'accès | `infrastructure.securite` | `ReglesAcces…` |
| Un écouteur d'événement | `infrastructure.evenement` | `…Ecouteur` |
| Une tâche planifiée | `infrastructure.planification` | `…Tache` |
| Des propriétés de configuration | `infrastructure.proprietes` | `Proprietes…` |
| Du câblage Spring | `infrastructure.config` | `Configuration…` |
| Un contrôleur REST | `api.controller` | `…Controller` |
| Un DTO HTTP | `api.dto` | `…Demande`, `…Reponse` |
| Une conversion de **structure** (DTO ⇄ commande/requête/vue) | `api.mappeur` | `…Mappeur` |
| Une conversion de **sens** (exception → problème, code → message) | `api.traducteur` | `…Traducteur` |

## 2. Principes SOLID

Ils s'appliquent aux deux langages. Le tableau dit **comment** chacun se traduit concrètement ici et ce qui le vérifie.

| Principe | Java (backend) | React / TypeScript (frontend) | Vérification |
|---|---|---|---|
| **S** — Responsabilité unique | Une classe = une raison de changer. Un cas d'utilisation = **un** `…Gestionnaire` avec **une** méthode publique `traiter`. Un contrôleur ne fait que traduire HTTP ⇄ commande/requête. Un adaptateur ne fait qu'adapter. | Un composant = un rôle : **affichage** (ui) séparé de la **logique** (hook de cas d'utilisation dans `application/`) et de l'**accès aux données** (gateway dans `infrastructure/`). Un hook = un cas d'utilisation. | Checkstyle/ESLint (taille, complexité) · ArchUnit/boundaries (couches) · revue |
| **O** — Ouvert/fermé | Étendre par **ajout** : nouvelle stratégie, nouvel adaptateur, nouvelle entrée de registre (ex. `ChampTriUnite`), nouveaux beans — jamais en modifiant un `switch` central. Pas de `instanceof` en cascade. | Étendre par **composition** : props, `children`, composants spécialisés qui enveloppent un composant générique (`ModaleFormulaire` → `ModaleNouvelleUnite`) ; registres (écrans E2E, traductions) plutôt que conditions. | revue · ESLint `complexity` |
| **L** — Substitution de Liskov | Toute implémentation d'un port respecte le **même contrat observable, erreurs comprises** : une suite de **tests de contrat** par port s'exécute contre **chaque** implémentation (adaptateur JDBC **et** double en mémoire). | Idem pour chaque port (`UniteGateway`, `ServiceAuthentification`, `ResolveurLocataire`) : suite de contrat exécutée contre l'adaptateur HTTP (MSW) **et** le double en mémoire. Un composant qui accepte une prop d'un type l'honore pour toutes ses valeurs. | tests de contrat (bloquants) |
| **I** — Ségrégation des interfaces | Ports étroits, **lecture séparée de l'écriture** (`UniteRepository` ≠ `UniteLecture`). La signature rend l'invalide impossible : `LocataireId` exigé, objets valeur plutôt que primitifs, `Pagination` validée. | Props minimales et typées ; pas d'objet « fourre-tout » passé en prop. Ports par besoin (`PreferencesUtilisateur` ≠ `ServiceAuthentification`). Types discriminés pour les états (`chargement` / `erreur` / `donnees`) plutôt que des booléens combinables. | revue · TypeScript strict · ArchUnit (signatures des ports) |
| **D** — Inversion des dépendances | Le domaine et l'application dépendent de **ports** ; les adaptateurs sont choisis par la configuration Spring (`infrastructure.config`). Aucune condition « quel adaptateur ? » dans le code métier. | Les composants et hooks dépendent des **ports** ; seule la racine de composition `app/` choisit et injecte les adaptateurs (contexte React). Aucun `fetch` hors de `infrastructure/`. | ArchUnit (règles 1–4) · eslint-plugin-boundaries (seul `app` importe `infrastructure`) |

## 3. Clean code

### 3.1 Règles communes

| Règle | Seuil | Outil Java | Outil TS |
|---|---|---|---|
| Longueur de fonction/méthode | ≤ 20 lignes visées, **40 bloquant** | Checkstyle `MethodLength` | ESLint `max-lines-per-function` |
| Paramètres | ≤ 4 (sinon un objet valeur/commande) | Checkstyle `ParameterNumber` | ESLint `max-params` |
| Complexité cyclomatique | ≤ 8 visée, **10 bloquant** | Checkstyle `CyclomaticComplexity` | ESLint `complexity` |
| Imbrication | ≤ 3 ; **retours anticipés** plutôt qu'imbrication | Checkstyle `NestedIfDepth` | ESLint `max-depth` |
| `TODO` sans ticket | interdit (`TODO(VF-123)` seulement) | Checkstyle `TodoComment` | revue |
| Code mort, code commenté | interdit | revue · IDE | ESLint `no-unused-vars` · revue |
| Commentaires | uniquement le **pourquoi** ou une contrainte réglementaire, jamais le *quoi* | revue | revue |
| Nommage | langage métier du [glossaire](../glossaire.md) ; booléens `est…`/`a…`/`peut…`/`doit…` ; pas d'abréviation obscure ; pas de préfixe `I` aux interfaces | revue | revue |
| Duplication | une règle métier existe à **un** endroit ; pas de copier-coller de logique | revue | revue |
| Valeurs magiques | constantes nommées ou objets valeur | revue | revue |
| Libellé visible en dur | interdit | ArchUnit (règle 11) | ESLint `i18next/no-literal-string` |

### 3.2 Java

- **Objets valeur** (records) pour les identifiants, montants, codes, périodes : `UniteId`, `Montant`, `Nip`, `PeriodeGarantie` — jamais `String`/`UUID`/`long` nus dans les signatures de ports ou d'agrégats.
- **Immuabilité par défaut** : records, champs `final`, collections exposées non modifiables (`List.copyOf`). Pas de setters dans le domaine.
- **Pas de modèle anémique** : l'agrégat porte ses règles (`unite.reaffecter(division, dateEffet, aujourdhui)`), le gestionnaire orchestre.
- **Exceptions métier typées** avec `code` stable ; jamais de code d'erreur en retour, jamais de `null` silencieux : `Optional` en retour de lecture, exception typée sinon. Pas de `catch` vide ni de `catch (Exception)` hors du gestionnaire d'erreurs global.
- **Horloge, identifiants, aléatoire injectés** (`Horloge`, `GenerateurIdentifiant`) ; ni `now()` ni `randomUUID()` dans le domaine ou l'application (ArchUnit règle 7).
- Pas de `static` mutable ni de singleton maison ; injection par **constructeur** uniquement (pas d'injection par champ).
- **Accès aux données** ([ADR 0189](../adr/0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md)) : Spring Data JPA et **HQL** seulement, paramètres nommés, jamais de concaténation, tri via liste blanche. Ni `JdbcClient`, ni `JdbcTemplate`, ni requête native, sauf dans les paquets de dialecte ; les classes antérieures sont nommées dans une liste qui ne fait que raccourcir (`AccesAuxDonneesTest`, bloquant). Verrou applicatif : `VerrouTransactionnel` ; lot de file : `ReservationFile`. Recettes de conversion : [guide de migration](../architecture/07-guide-migration-jpa-hql.md).
- `var` autorisé si le type est évident à la lecture de la ligne.
- Flux (`Stream`) courts et lisibles ; au-delà de 4 opérations, extraire des méthodes nommées.
- Outils : Checkstyle (bloquant), ArchUnit (bloquant). *NullAway et SpotBugs (`SQL_INJECTION`) ne sont pas encore configurés : ces deux règles relèvent de la revue jusqu'à leur ajout.*

### 3.3 React / TypeScript

- **TypeScript strict** (`strict`, `noUncheckedIndexedAccess`) ; **interdits** : `any`, assertions non nulles `!`, `@ts-ignore` (`@ts-expect-error` motivé seulement dans les tests).
- **Composants fonctionnels** uniquement ; un composant exporté par fichier ; nom en `PascalCase` = nom du fichier.
- **Aucune logique métier dans un composant** : règles dans `domaine/`, orchestration dans les hooks de `application/`. Un composant reçoit des données et des callbacks, il rend du JSX.
- **État** : état serveur via TanStack Query (clés incluant le locataire) ; état local minimal ; **état dérivé calculé**, jamais dupliqué dans un `useState`. Pas de `useEffect` pour synchroniser deux états.
- **Hooks** : règles des hooks respectées (ESLint `react-hooks`, bloquant) ; dépendances exhaustives.
- **Immuabilité** : `readonly` sur les types de données, pas de mutation de props ni d'état.
- **Accessibilité d'abord** : éléments natifs (`button`, `select`, `dialog`) plutôt que des `div` cliquables (ESLint `jsx-a11y` strict).
- **Styles** : jetons CSS du système de design uniquement ; pas de couleur en dur ; pas de `position: fixed/sticky` recouvrante.
- **Formats** : `formaterMontant`, `formaterDate`, `formaterNombre` (Intl) uniquement.
- Outils : ESLint (`strictTypeChecked`, `jsx-a11y` strict, `react-hooks`, `boundaries`, `i18next`, `import-x/no-cycle`) bloquant, `tsc --noEmit` bloquant.

### 3.4 Journalisation et erreurs (ADR 0048, PLA-09)

À appliquer **dès la création de chaque classe**. Le journal applicatif (diagnostic) n'est pas le journal d'audit
(preuve, ADR 0011) : une action à prouver va dans l'audit, jamais seulement dans le journal applicatif.

| Règle | Contrôle |
|---|---|
| SLF4J 2 + Logback (défaut Spring Boot) : `private static final Logger JOURNAL = LoggerFactory.getLogger(Classe.class);` | ArchUnit `JournalisationTest` |
| Interdits : `System.out/err`, `printStackTrace`, `java.util.logging`, Log4j, Commons Logging, Logback direct, `LoggerFactory.getLogger(String)` | ArchUnit, Checkstyle `IllegalImport` |
| **Le domaine ne journalise pas.** L'api non plus, sauf `TraitementErreursController` (point de capture HTTP). | ArchUnit |
| Commandes : **aucune ligne dans les gestionnaires** — l'intercepteur transverse `JournalisationCommandesIntercepteur` écrit INFO « traitée » (durée) ou « refusée » (code). Une requête (lecture) n'est pas journalisée. Sortie JSON structurée ECS (`VINAFOOD_JOURNAL_FORMAT`, texte en local et en test). | `JournalisationWebTest` |
| Infrastructure : intégrations, tâches, écouteurs, boîte d'envoi, erreurs techniques. | revue |
| **ERROR** = inattendu, à corriger : **une seule fois, au point de capture**, avec l'exception en dernier argument (pile). **WARN** = dégradé ou repris automatiquement : nom de l'exception seulement. **INFO** = événement métier significatif. **DEBUG** = diagnostic. | revue, tests avec `JournalCapture` |
| Jamais « journaliser puis relancer » ; jamais de `catch` vide ; une `ExceptionMetier` n'est jamais un ERROR (elle devient un 4xx). | Checkstyle `EmptyCatchBlock`, revue |
| Messages **paramétrés** (`JOURNAL.info("Bon {} fermé", id)`), jamais concaténés. | Checkstyle `journalConcatene` |
| **Loi 25** : seulement identifiants techniques, codes, compteurs, durées. Jamais nom, courriel, téléphone, NIP/permis, contenu d'un événement, corps de requête, en-tête `Authorization`, jeton, secret. Le masquage de la sortie JSON n'est qu'une défense en profondeur. | revue, `MasquageJournal` |
| Contexte (MDC) : ne jamais appeler `MDC` directement — passer par `commun.infrastructure.journal.ContexteJournal` (portées `try-with-resources` qui rétablissent l'état ; attention, les ressources d'un `try` se ferment **avant** ses `catch` : journaliser une erreur dans une méthode appelée sous la portée). Clés : `correlation` (`CorrelationFiltre`), `locataire` et `utilisateur` (`ContexteJournalFiltre`, après l'authentification), `operation`. | ArchUnit `JournalisationTest` |
| Nouvelle tâche planifiée : ouvrir `ContexteJournal.passage("<module>.<tache>")`, poser `ContexteJournal.locataire(id)` par locataire servi, capturer `DataAccessException` (WARN) puis `RuntimeException` (ERROR avec pile) **par locataire** pour servir les autres. | revue |
| Erreur HTTP inattendue : ne rien attraper dans le contrôleur ; `TraitementErreursController` répond 500 `commun.erreur-interne` sans détail et journalise une fois ; tout problème RFC 9457 porte `instance = urn:vinafood:requete:<X-Request-Id>`. | `CorrelationErreursWebTest` |
| Client React : aucune `console.*` (ESLint `no-console`) ; erreurs attendues par `AlerteErreur` ; erreurs de rendu par la frontière du routeur : `errorElement: <PageErreurInattendue />` sur toute route racine (aucune classe React nécessaire). | ESLint `no-console`, `routes.test.tsx` |
| Tests : une décision de journalisation qui compte (ERROR unique avec pile, absence de PII, contexte) se teste avec l'appender `support/JournalCapture`. | revue |

## 4. Multi-locataire et multi-langue

| Règle | Outil |
|---|---|
| Ports `…Repository` / `…Lecture` reçoivent un `LocataireId` ; agrégats portent leur `LocataireId` | ArchUnit (règle 9) |
| Pas de `static` mutable ni de `ThreadLocal` applicatif : port `ContexteLocataire` | ArchUnit (règle 10) |
| Portée du tenant posée par `PorteeLocataire` au début de chaque transaction ; mécanisme de la base choisi par configuration, démarrage refusé sans lui | `PorteeLocataireContrat` · `ChoixDuDialecteTest` |
| Toute table métier : `locataire_id NOT NULL`, RLS `FORCE`, unicités et index incluant `locataire_id` | test d'inspection du catalogue PostgreSQL |
| Ressource d'un autre locataire → 404 | suite d'isolation (API + JDBC) |
| Aucun texte utilisateur dans le code Java ; parité des clés `messages_*.properties` | ArchUnit (règle 11) · test de parité |
| Aucun libellé en dur côté client ; parité des clés `i18n/<langue>/*.json` ; pas de concaténation de traductions | ESLint `i18next/no-literal-string` · test de parité |
| Formats de montants, dates, nombres via `Intl` / `java.time.format` uniquement | revue · ESLint `no-restricted-syntax` hors utilitaires |
| Clés de cache client incluant le code du locataire | revue · tests de hooks |
| Chaque fonctionnalité livre ses libellés dans **toutes** les langues du produit | définition de terminé |

## 5. API

- REST, ressources au pluriel en français (`/unites`, `/bons-de-travail`), versionnées (`/api/v1`).
- Erreurs RFC 9457 avec `code` stable ; le client traduit le `code`.
- **Toute collection est paginée** (aucune liste non bornée) : pages numérotées `page`/`taille`/`tri` → `{elements, page, taille, total, totalPages}` pour les tableaux ; curseur `apres`/`taille` → `{elements, curseurSuivant}` pour les fils chronologiques ; `taille` ≤ 100 ; tri sur liste blanche. Seule exception : référentiels bornés `@ReferentielBorne` (≤ 200). Vérifié par ArchUnit. Détail : [architecture §3](../architecture/02-architecture-logicielle.md#7-contrat-dapi).
- Côté client : `Pagination` (tableaux, état dans l'URL) ou `ChargerPlus` (bouton « Afficher plus », jamais de défilement infini automatique).
- Montants en **cents** (entier), dates ISO-8601, identifiants UUID.
- **OpenAPI à jour dans le même changement** : `docs/api/openapi.json`, vérifié par test.

## 6. Tests

### 6.1 Niveaux

| Niveau | Portée | Outils | Budget |
|---|---|---|---|
| Unitaire | domaine, gestionnaires, validators, mappeurs, composants, hooks | JUnit 6 + AssertJ · Vitest + Testing Library | < 60 s par projet |
| Contrat de port | chaque port, contre **chaque** implémentation (LSP) | interfaces de test JUnit / suites Vitest partagées | — |
| Intégration | API + base réelle, isolation des locataires | Spring Boot Test + **Testcontainers PostgreSQL** + MockMvc | — |
| Architecture | règles de dépendance, sécurité (matrice route × rôle), profils, conventions | ArchUnit, tests paramétrés | — |
| Bout en bout | parcours utilisateur, a11y, mise en page, langues, locataires | **Playwright** (projet `e2e/`) + axe-core | chaîne PR < 20 min |
| Mutation | domaine, application, infrastructure | PIT · Stryker | MSI ≥ 80 % (≥ 90 % domaine) |

**Suites lancées séparément** ([ADR 0166](../adr/0166-suites-de-tests-lancees-separement.md)) : chaque niveau a sa commande et son
job de CI ; `scripts/tester.sh <suite>…` les enchaîne une à une.

| Suite | Sélection | Commande |
|---|---|---|
| analyse | Checkstyle | `./mvnw validate` |
| unitaires | tout test non étiqueté (ni Spring, ni conteneur) | `./mvnw verify -Punitaires` |
| architecture | `@Tag("architecture")` · `@ArchTag("architecture")` | `./mvnw verify -Parchitecture` |
| integration | `@Tag("integration")`, hérité de `IntegrationPostgres` | `./mvnw verify -Pintegration` |
| bdd | `ScenariosBddTest` (Cucumber) | `./mvnw verify -Pbdd` |
| couverture | fusion des traces des quatre suites, portes JaCoCo | `./mvnw verify -Pcouverture` |
| interface | lint, tsc, Vitest avec couverture, construction | `npm run verifier` (ou chaque script) |
| écrans · parcours · exigences | e2e : axe-core et géométrie de chaque écran · specs des stories · un scénario JSON au moins par exigence fonctionnelle (VF-37) | `npm run test:ecrans` · `test:parcours` · `test:exigences` |

Rejouer quelques scénarios BDD : `./mvnw verify -Pbdd -Dcucumber.filter.name=".*(motif 1|motif 2).*"` (le motif couvre le nom
entier ; préférer des caractères ASCII, `.` tenant lieu d'une lettre accentuée).

Pile visée par les e2e (VF-57) : `VINAFOOD_E2E_API` et `VINAFOOD_E2E_CLIENT` ensemble désignent une pile déjà démarrée (aucun
serveur n'est alors lancé par Playwright) ; sans elles, Playwright démarre la pile de poste (8122 / 5191).
`VINAFOOD_E2E_SERVICES` déclare les services externes que cette pile joint, liste séparée par des virgules : `oidc` (Keycloak
fédéré à l'annuaire LDAP fictif, ST-14) et `entra` (bac à sable Entra ID, MT-12 a, profil compose `entra`). Aucun par défaut :
une spec qui en dépend est **sautée, motif affiché** (`e2e/src/services.ts`), jamais en échec sur un délai d'attente. Le service
compose `e2e` déclare `oidc` ; la CI démarre le profil `entra` et déclare `oidc,entra`. Une spec ne dépend ni d'une base vierge
ni de l'ordre des specs : elle pose par l'API ce qu'elle lit (données propres retrouvées par leur nom, ou « créer si absent »),
ou lit l'état de façon tolérante (parcourir les pages d'une liste plutôt que lire la première).

Un test qui démarre Spring, un conteneur ou la base porte l'étiquette `integration` (garde `SuitesDeTestsTest`). Sans profil,
`./mvnw verify` lance toutes les suites du serveur puis les portes.

### 6.2 Structure AAA — obligatoire pour tout test

Chaque test suit **Arrange / Act / Assert**, rendu **explicite** par trois commentaires de section, dans cet ordre :

```java
@Test
void doitCloreLAffectationCouranteLaVeilleDeLaReaffectation() {
    // Arrange
    Unite unite = UniteFabrique.affecteeA(TRANSPORT_CAMION, depuis("2022-03-15"));

    // Act
    unite.reaffecter(MECANIQUE, LocalDate.parse("2026-09-01"), AUJOURDHUI);

    // Assert
    assertThat(unite.affectations())
            .containsExactly(
                    Affectation.close(TRANSPORT_CAMION, depuis("2022-03-15"), LocalDate.parse("2026-08-31")),
                    Affectation.ouverte(MECANIQUE, LocalDate.parse("2026-09-01")));
}
```

```tsx
it("affiche le résumé d’erreurs et y place le focus quand le NIV est invalide", async () => {
  // Arrange
  const utilisateur = userEvent.setup();
  rendreAvecFournisseurs(<ModaleNouvelleUnite ouverte />);
  await utilisateur.type(screen.getByLabelText(/NIV/), "1FUJGLDR5CLBP8834");

  // Act
  await utilisateur.click(screen.getByRole("button", { name: "Enregistrer l’unité" }));

  // Assert
  const resume = screen.getByRole("alert");
  expect(resume).toHaveTextContent("Le formulaire contient 1 erreur");
  expect(resume).toHaveFocus();
});
```

| Règle | Détail |
|---|---|
| Trois sections, dans l'ordre | `// Arrange`, `// Act`, `// Assert`. `// Arrange` peut être omis **seulement** s'il n'y a rien à préparer. |
| **Une seule action** | La section Act contient l'appel au comportement testé, et rien d'autre. Plusieurs actions = plusieurs tests. |
| Action et vérification indissociables | `// Act & Assert` toléré **uniquement** pour une exception ou un rejet attendu (`assertThatThrownBy(...)`, `expect(...).rejects`, `expect(() => ...).toThrow()`). |
| Aucune action dans Assert | Pas d'appel modifiant l'état dans la section Assert (ex. retirer des événements, cliquer). |
| Pas de logique dans un test | Ni `if`, ni boucle, ni `try/catch` : utiliser des tests paramétrés (`@ParameterizedTest`, `it.each`). |
| Un comportement par test | Plusieurs assertions sont permises si elles décrivent **le même** résultat ; sinon, découper. |
| Préparation lisible | Fabriques et constructeurs de données de test nommés (`UniteFabrique`, `Unites.caracteristiques(...)`) plutôt que des montages répétés. |
| Nommage | Phrase métier : `doitRefuserUneReaffectationVersLaDivisionCourante()`, `it("affiche le résumé d’erreurs et y place le focus")`. |
| Indépendance | Aucun ordre implicite entre tests ; données créées par chaque test ; horloge et identifiants fixés. |
| E2E | Même règle ; un parcours long est découpé en tests ou en `test.step` respectant AAA. **Données de test dans des fichiers JSON** (`e2e/donnees/*.json`) validés au chargement (`e2e/src/donnees.ts`) ; aucun littéral métier dans un test ; les cas paramétrés itèrent sur les entrées JSON (un test par entrée) ; les valeurs uniques (numéro d'unité, NIV) sont générées à l'exécution à partir des gabarits JSON. |
| Exceptions | Les **utilitaires de test** (fabriques, contrôles génériques, suites de contrat abstraites) ne sont pas des tests ; les tests qui les invoquent respectent AAA. |

**Vérification automatique** (bloquante) : un test de conventions dans chaque projet analyse les sources de test et échoue si une méthode `@Test`/`@ParameterizedTest` (Java) ou un `it`/`test` (Vitest, Playwright) ne contient pas les marqueurs dans l'ordre, ou contient plus d'une section Act.

### 6.3 Couverture — 96 % minimum

| Porte | Seuil **bloquant** | Outil |
|---|---|---|
| Lignes, agrégé du projet | **≥ 96 %** | JaCoCo `BUNDLE` · Vitest v8 |
| Branches, agrégé | ≥ 92 % | JaCoCo · Vitest v8 |
| **Lignes, chaque classe / chaque fichier** | **≥ 96 %** | JaCoCo `CLASS` · Vitest `perFile: true` |
| **Branches, chaque classe / chaque fichier** | **≥ 92 %** | JaCoCo `CLASS` (depuis VF-79) · Vitest `perFile: true` |
| Paquets `domaine` | 100 % lignes et branches | JaCoCo (règle par paquet) |
| Cliquet | la couverture ne baisse jamais, même au-dessus du seuil | CI (comparaison au rapport de la branche principale) |
| Mutation | MSI ≥ 80 % global, ≥ 90 % domaine | PIT · Stryker |

- La porte vit **dans l'outil de construction** (`./mvnw verify` ou `-Pcouverture` après les suites, `npm run verifier`) : un build qui passe sous le seuil est impossible.
- **Exclusions nominatives** seulement (ex. `VinaFleetApplication`, `src/app/main.tsx`), chacune avec son motif en commentaire là où elle est déclarée ; jamais d'exclusion par paquet ou par motif générique.
- Le code exercé uniquement par les E2E compte pour **0 %** dans le rapport : écrire les tests unitaires ou d'intégration qui manquent.
- Écrire les tests là où ils ont du sens (invariants, autorisations, mappages, erreurs), pas là où le rapport est rouge ; un test sans assertion significative est détecté par la mutation.

### 6.4 Performance — SLI/SLO/SLA et tests de charge

| Règle | Outil |
|---|---|
| Chaque endpoint a une ligne (classe, SLO, SLA, scénario, CSV) dans [sli-slo-sla.md](../performance/sli-slo-sla.md) | test `ContratApiDocumentationTest` (bloquant) |
| Chaque endpoint est exercé par un plan JMeter du module, alimenté par des **fichiers CSV** ; les plans vivent dans le **projet séparé `perf/`**, sans dépendance vers `backend/` ou `frontend/` | revue · test (existence du plan et du CSV cités) |
| Les SLO tiennent sous charge nominale **sur le jeu « volume »** | `perf/outils/verifier-slo` (bloquant en fin d'itération et avant mise en production) |
| Toute nouvelle table : volumes au §4.1 et génération dans le contexte Liquibase `volume` | revue |
| Requêtes indexées pour chaque filtre et tri autorisé ; aucune requête N+1 | revue · plan d'exécution (`EXPLAIN`) des requêtes L2 joint à la revue |

## 7. Accessibilité et interface

Voir [03-design-ux-accessibilite.md](../architecture/03-design-ux-accessibilite.md). En résumé : WCAG 2.2 AA, 0 violation axe-core par écran × état × thème, 4 largeurs de référence, aucune superposition, cibles ≥ 44 px, contrastes calculés, clavier complet.

## 8. Sécurité

- Refus par défaut ; toute route est déclarée avec ses rôles et ajoutée à la matrice de test.
- Validation des entrées **aux frontières** (DTO → validator) ; le domaine revalide ses invariants.
- Aucun secret dans le dépôt (secrets de dev marqués comme tels, uniquement dans le profil `local`).
- Dépendances auditées en CI : `./mvnw org.owasp:dependency-check-maven:check`, `npm audit --audit-level=high`.
- Renseignements personnels : minimisation, registre tenu à jour dans `docs/` à chaque nouveau champ personnel.

## 8bis. OWASP

- Référentiels : **OWASP ASVS** (version en vigueur, **niveau 2**), **OWASP API Security Top 10 (2023)**, **OWASP Top 10** (édition en vigueur).
- Chaque récit remplit la **grille OWASP** de sa fiche (ASVS niveau 2, API Top 10, Top 10 ; modèle à établir avec les premiers récits d'antibiogouvernance) : chaque risque est *applicable* (contrôle + test) ou *non applicable* (justification). Les contrôles de sécurité de la solution sont décrits dans l'[architecture de sécurité du dossier d'analyse](../dossier-analyse/03_architecture/10_securite.md).
- Contrôles systématiques : autorisation objet (API1 : `LocataireId`, RLS, 404), fonction (API5 : matrice route × rôle), propriétés (API3 : DTO explicites), ressources (API4 : pagination, bornes, quotas, débit), injection (SQL paramétré, tri sur liste blanche), en-têtes et CORS (API8), inventaire (API9 : OpenAPI + SLO), dépendances sans vulnérabilité élevée, erreurs RFC 9457 sans détail technique, journalisation sans secret.
- Tests de sécurité automatisés par récit : refus d'accès (rôle, locataire, cohorte), entrées hostiles (bornes, injection, champs inattendus), limitation de débit si route publique.

## 9. Flux de travail

- Branche par récit (`VF-123-reaffecter-unite`), demande de fusion avec la **définition de terminé** cochée.
- **Fusion** : dans `develop` seulement (`git merge --no-ff`), jamais directement dans `main`. Après chaque fusion poussée, toute
  branche autre que `develop` et `main` déjà fusionnée dans `develop` est supprimée **en local et sur le dépôt distant**
  (`git branch --merged develop`, `git branch -r --merged origin/develop`, puis `git branch -d` et `git push origin --delete`),
  worktree retiré d'abord. Une branche encore en cours (worktree actif, commits non fusionnés) est conservée.
- Messages de commit : impératif, en français, référence du récit (`VF-123 Réaffecter une unité à une division`).
- Décision structurante = **ADR** (format MADR) dans `docs/adr/`, numéroté, avec options écartées et conséquences.

## 10. Définition de « terminé »

- [ ] Fiche du récit (rattachée au critère `DV-x.y` et à l'exigence de la matrice de traçabilité) rédigée **avant** l'implémentation : analyse, étude, séquence, MCD, contrat, grille OWASP, plan de tests ; complétée par la validation
- [ ] Critères d'acceptation du récit couverts par des tests automatisés, **tous au format AAA**
- [ ] Couverture **≥ 96 %** global et **par classe/fichier** ; domaine 100 % ; MSI maintenu ou amélioré
- [ ] Principes SOLID et règles de clean code respectés (§2, §3) ; ArchUnit, boundaries, Checkstyle, ESLint, tests de conventions : 0 violation
- [ ] Si UI : axe-core 0 violation dans chaque état et thème, clavier complet, aucune superposition, 4 largeurs
- [ ] Sécurité : entrées validées, autorisation en refus par défaut, aucun secret, dépendances auditées
- [ ] Données et accès isolés par locataire (tests d'isolation verts) ; libellés livrés dans toutes les langues (parité verte), mise en page vérifiée dans chaque langue
- [ ] OpenAPI, documentation et glossaire à jour dans le même changement
- [ ] ADR rédigé si décision structurante
- [ ] Endpoint documenté (SLI/SLO/SLA), plan JMeter + CSV à jour, profil nominal exécuté sur le jeu « volume » : SLO tenus, statut renseigné
