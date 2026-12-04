# VF-00b — Gabarit de tenant alimentaire

| | |
|---|---|
| Exigences | ENF-35 (aucune référence fonctionnelle statique), EF-61 (paramètres configurables par l'organisation) |
| Modules | `referentiel` (gabarit, application), `locataire` (événement d'inscription) |
| Dépend de | VF-00a |
| Décision | [ADR 0106](../adr/0106-gabarit-de-referentiels-applique-a-l-inscription.md) |

## Récit

En tant qu'**opératrice de la plateforme**, quand j'inscris un donneur d'ordre, je veux que son tenant naisse avec les référentiels
des services alimentaires déjà remplis. Ainsi son administratrice ajuste des listes existantes au lieu de tout saisir.

## Critères d'acceptation

| # | Critère |
|---|---|
| CA-1 | À l'inscription, le tenant reçoit chaque type du gabarit configuré (`vinafood.referentiel.gabarit`) comme catalogue, avec ses valeurs initiales, ses libellés `fr-CA` / `en-CA` et leur ordre, en vigueur dès le jour de l'inscription. |
| CA-2 | Le gabarit `services-alimentaires` couvre les 23 types de [08_referentiels_dynamiques.md §2](../AM011681_Dossier_Analyse/03_architecture/08_referentiels_dynamiques.md). |
| CA-3 | Inscription et gabarit forment une seule unité de travail : si le gabarit échoue (gabarit inconnu, valeur invalide), le tenant n'est pas inscrit. |
| CA-4 | L'application du gabarit est consignée une seule fois au journal de configuration du tenant (domaine `referentiel.gabarit.appliquer`, objet : code et version du gabarit, acteur : l'opératrice). |
| CA-5 | Le tenant modifie ensuite librement ces catalogues (libellés, ajout, retrait de valeurs) ; aucun autre tenant ne les voit (RLS). |
| CA-6 | Les tenants de démonstration (contexte `demo`) portent les mêmes catalogues que le gabarit ; les catalogues de santé hérités de VinaMedic sont retirés de la démonstration. |

Hors périmètre, reporté à la première story qui en a besoin (ADR 0106) :
- **attributs de valeur** : facteur d'unité, pictogramme d'allergène, heure de service, bornes de coût, dates de saison ;
- **hiérarchie** des catégories de denrées.

Responsables : VF-02 (unités, allergènes, catégories), VF-07 (types de repas), VF-06 (intervalles de coût).

## Conception

### Séquence

```mermaid
sequenceDiagram
  actor O as Opératrice plateforme
  participant L as LocataireController
  participant I as InscrireLocataireGestionnaire
  participant T as TransactionPlateforme
  participant R as LocataireRepository
  participant P as PublicateurEvenements
  participant E as LocataireInscritEcouteur (referentiel)
  participant G as AppliquerGabaritGestionnaire
  participant S as GabaritsReferentiels (JSON)
  O->>L: POST /api/v1/plateforme/locataires
  L->>I: traiter(InscrireLocataireCommande)
  I->>T: executer
  T->>R: ajouter(locataire) [portée plateforme]
  T->>P: publier(LocataireInscrit)
  P->>E: (synchrone, même transaction)
  E->>G: traiter(AppliquerGabaritCommande(tenant, gabarit, opératrice))
  G->>S: charger(gabarit)
  G->>G: catalogues + valeurs [portée du nouveau tenant]
  G-->>E: n catalogues
  Note over T: commit, ou rollback de tout (CA-3)
  L-->>O: 201 Created
```

### Données

Le MCD ne change pas : `referentiel.catalogue` et `referentiel.valeur_catalogue` (clé `(locataire_id, id)`, RLS forcée). Le
gabarit est une **ressource versionnée** : `backend/src/main/resources/referentiel/gabarits/services-alimentaires.json`.

```json
{ "code": "services-alimentaires", "version": 1,
  "catalogues": [ { "code": "type-repas", "libelles": { "fr-CA": "…", "en-CA": "…" },
                    "valeurs": [ { "code": "DEJEUNER", "libelles": { "fr-CA": "Déjeuner", "en-CA": "Breakfast" } } ] } ] }
```

L'ordre d'une valeur est son rang × 10, ce qui laisse de la place pour insérer des valeurs entre deux.

### Contrat

- **Aucune nouvelle route.** `POST /api/v1/plateforme/locataires` est inchangé ; les catalogues se lisent par les routes existantes
  `/api/v1/referentiels/catalogues`.
- **Événement de domaine** `locataire.domaine.evenement.LocataireInscrit(locataire)` ; l'acteur consigné est l'opératrice de la requête (`ContexteUtilisateur`). Le module `referentiel` le lit,
  ce que la règle 5 autorise.
- **Port** `referentiel.application.port.GabaritsReferentiels` : `Optional<GabaritVue> charger(String code)` (vues `GabaritVue`, `CatalogueGabaritVue`, `ValeurGabaritVue` ; le schéma JSON reste propre à l'adaptateur). Adaptateur :
  `infrastructure.gabarit.adaptateur.GabaritsReferentielsJsonAdaptateur`.

### Grille OWASP

| Risque | Réponse |
|---|---|
| A01 Contrôle d'accès | Route inchangée (`plateforme.locataires.administrer`) ; écritures sous la portée RLS du seul nouveau tenant. |
| A03 Injection | Requêtes paramétrées existantes ; codes et libellés du gabarit validés par les objets valeur du domaine. |
| A04 Conception | Unité de travail unique (CA-3) ; gabarit choisi par configuration, jamais par une condition dans le code. |
| A05 Configuration | Gabarit inconnu : l'inscription échoue en mode fermé (erreur serveur, rien d'inscrit). |
| A08 Intégrité | Gabarit lu du classpath seulement (pas d'URL, pas de fichier fourni par l'utilisateur) ; code et version consignés au journal (objet `services-alimentaires@1`). |
| A09 Journalisation | Une entrée au journal de configuration (CA-4) ; aucun renseignement personnel. |

## Essais

| Niveau | Essai |
|---|---|
| Unitaire | `AppliquerGabaritTest` : catalogues et valeurs créés, ordre par pas de 10, effet le jour même, auteur, désignation `code@version` ; gabarit inconnu (code `referentiel.gabarit-introuvable`, rien créé) ; valeur invalide refusée. |
| Unitaire | `GabaritsReferentielsJsonAdaptateurTest` : le JSON livré couvre les 23 types dans l'ordre du document ; codes valides et uniques ; libellés fr-CA et en-CA ; allergènes prioritaires ; code hors format ou absent (traversée de chemin) ; gabarit malformé. |
| Unitaire | `CommandesLocataireTest` : `LocataireInscrit` est publié à l'intérieur de l'unité de travail ; une inscription invalide ne publie rien. |
| Unitaire | `PariteDemoGabaritTest` (paramétré, un essai par catalogue et par valeur) : `demo-gabarit.sql` porte chaque entrée du gabarit, dans son ordre, pour les deux tenants de démonstration. |
| Intégration (PostgreSQL) | `DestructionLocataireControllerTest` : la destruction d'un tenant efface aussi les catalogues du gabarit (décompte dérivé du gabarit).|
| Intégration (PostgreSQL) | `GabaritInscriptionTest` : inscription par l'API puis lecture des 23 catalogues par le tenant ; valeurs dans l'ordre ; une seule entrée au journal avec la version ; catalogue d'un autre tenant introuvable (404) ; le tenant renomme un catalogue du gabarit et y ajoute une valeur (CA-5) ; gabarit introuvable → 500 et aucun tenant inscrit (CA-3). |
| BDD | [`16-gabarit-tenant.md`](../../backend/src/bdd/scenarios/16-gabarit-tenant.md) : 5 scénarios (ENF-35, EF-61, ENF-24, refus). |
| Démonstration | Profil `local` sur base neuve : 23 catalogues et 113 valeurs par tenant de démonstration ; sites reliés au type de site. |

## Revue

Revue `gardien-architecture` du 3 décembre 2026 : trois points bloquants, tous corrigés :
- `GabaritIntrouvable` étend désormais `ExceptionMetier` ;
- convention AAA respectée dans trois essais ;
- régression du décompte de destruction corrigée.

Points « à corriger » traités : vues dans `application.vue`, version du gabarit au journal, isolation prouvée par l'API, test de
parité paramétré, glossaire, base locale à recréer.

Suggestions reportées :
- validation du gabarit au démarrage (S1) ;
- acteur porté par l'événement (S2) ;
- insertion par lot à l'inscription, à mesurer avec `mt01.jmx` (S4).
