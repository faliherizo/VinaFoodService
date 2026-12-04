# VF-03b — Portée de la tarification : chef de site (prix de ses sites), fournisseur (ses listes, chargement)

| | |
|---|---|
| Exigences | EF-09 (prix par fournisseur tenus à jour par **chargement automatisé** : le fournisseur charge lui-même **ses** listes), EF-52 (le prestataire voit **ce qui le concerne** : les prix et contrats de ses sites) ; ENF-11 (moindre privilège), ENF-24 (isolement : un partenaire ne lit que son périmètre) |
| Modules | `commun` (permissions effectives : fournisseur rattaché), `identite` (nature de l'organisation de l'utilisateur), `tarification` (périmètre de lecture et de chargement) — serveur et client |
| Dépend de | VF-03 (prix et contrats), VF-01c (portée d'organisation, ADR 0107), VF-26 (organisation de l'utilisateur, provisionnement) |
| Décisions | [ADR 0139](../adr/0139-perimetre-de-la-tarification-fournisseur-et-sites.md) |
| Suite | VF-03c (chargements simultanés), VF-09 (portail fournisseur : bons de commande, contrats du fournisseur), VF-21 (contrôle des factures) |

## Récit

En tant que **fournisseur** du donneur d'ordre, je charge moi-même **mes** listes de prix et je consulte leur rapport de
contrôle et leurs lignes en quarantaine : je corrige et je recharge sans passer par la conseillère. Je ne vois ni les listes des
autres fournisseurs, ni les contrats, ni le seuil de variation en écriture.

En tant que **chef de site** (ou gérant d'un prestataire), je consulte les **prix de mes sites** : les listes des fournisseurs
qui ont un contrat en cours ou à venir sur un de mes sites, et ces contrats. Je ne charge ni n'examine rien.

Aujourd'hui, ces deux populations reçoivent 403 `tarification.portee.refusee` (échec fermé de VF-03).

## Critères d'acceptation

### Périmètre résolu côté serveur

| # | Critère |
|---|---|
| CA-1 | **Fournisseur rattaché** : à chaque requête, la résolution des permissions (ADR 0107) lit l'organisation de l'utilisateur ; si sa nature est `FOURNISSEUR`, les permissions effectives portent ce **fournisseur rattaché** (jamais lu du jeton). Ses permissions restent restreintes à aucun site (ADR 0107). |
| CA-2 | **Périmètre de la tarification** pour une permission détenue : **tout le tenant** si elle vaut pour tout le tenant ; sinon **le fournisseur** si l'utilisateur est rattaché à un fournisseur ; sinon **ses sites** si elle vaut sur au moins un site ; sinon 403 `tarification.portee.refusee` (échec fermé, inchangé). |
| CA-3 | Les **écritures de la conseillère** (examen de la quarantaine, contrats, prix convenus, seuil) exigent toujours le périmètre « tout le tenant » : 403 `tarification.portee.refusee` sinon. |

### Fournisseur

| # | Critère |
|---|---|
| CA-4 | **Listes de prix** : la page ne contient que les listes de **son** fournisseur ; un filtre sur un autre fournisseur rend une page vide. Une liste d'un autre fournisseur, et ses lignes, rendent 404 `tarification.liste.introuvable` (comme un autre tenant). Le **résumé** de la quarantaine ne compte que ses listes. |
| CA-5 | **Chargement** (`tarification.charger`) : accepté pour **son** fournisseur ; pour un autre fournisseur, 403 `tarification.portee.refusee`, et rien n'est conservé. |
| CA-6 | **Contrats** (liste et fiche) : 403 `tarification.portee.refusee` (les contrats du fournisseur viendront avec son portail, VF-09). |
| CA-7 | **Références** : les fournisseurs se limitent au sien, les sites sont vides ; le périmètre `FOURNISSEUR` est rendu. Le **seuil** se lit (il explique la quarantaine). |

### Chef de site, prestataire

| # | Critère |
|---|---|
| CA-8 | **Fournisseurs de ses sites** : ceux d'un contrat dont la fin n'est pas passée au jour du tenant et qui dessert au moins un des sites où la permission vaut. |
| CA-9 | **Listes de prix** : seulement celles des fournisseurs de ses sites (filtre, résumé, fiche et lignes ; 404 hors périmètre). Aucun fournisseur de ses sites : page vide. |
| CA-10 | **Contrats** : seulement ceux qui desservent au moins un de ses sites (liste et fiche ; 404 hors périmètre). |
| CA-11 | **Références** : fournisseurs de ses sites, ses sites ; périmètre `SITES`. Chargement : 403. |

### Écran, données

| # | Critère |
|---|---|
| CA-12 | **Écran « Prix et contrats »** selon le périmètre rendu par les références : `TENANT` inchangé ; `FOURNISSEUR` sans l'onglet Contrats, sans la modification du seuil, sans « Accepter » ni « Rejeter », avec la carte de chargement (son fournisseur présélectionné) si la permission `tarification.charger` est détenue ; `SITES` sans carte de chargement, sans modification du seuil ni examen. Une phrase sous le titre dit le périmètre (« Vos listes de prix », « Prix des fournisseurs de vos sites »). |
| CA-13 | WCAG 2.2 AA (axe-core à 0 dans chaque état), 4 largeurs, cibles ≥ 44 px, aucun libellé en dur, parité fr-CA / en-CA. |
| CA-14 | Démonstration : le rôle fictif « Fournisseur (portail) » (`tarification.lire`, `tarification.charger`) ; l'e2e rattache un utilisateur à Distribution Nord et un chef de site au camp. |

## Conception

### Séquence — lister les listes de prix (chef de site)

```mermaid
sequenceDiagram
  actor U as Chef de site
  participant F as Filtre de sécurité (ResolutionPermissions)
  participant RP as ResoudrePermissionsGestionnaire
  participant G as ListerListesPrixGestionnaire
  participant P as PorteeTarification (→ PorteeUtilisateur)
  participant V as VisibiliteTarification
  participant C as ContratLecture
  participant L as ListePrixLecture
  U->>F: GET /api/v1/tarification/listes-prix
  F->>RP: permissions du sujet — appartenance, sites desservis, nature (fournisseur ?)
  F->>G: traiter(ListerListesPrixRequete)
  G->>P: perimetre(LIRE) — TENANT | FOURNISSEUR(f) | SITES(s) ; 403 si aucun
  G->>V: fournisseursVisibles(perimetre, aujourd'hui)
  V->>C: fournisseursDesservant(tenant, sites, aujourd'hui)
  G->>L: listes(tenant, critères + fournisseurs visibles, page)
  G-->>U: 200 page filtrée
```

### Séquence — charger une liste (fournisseur)

```mermaid
sequenceDiagram
  actor F as Fournisseur
  participant G as ChargerListePrixGestionnaire
  participant P as PorteeTarification
  F->>G: POST /api/v1/tarification/listes-prix?fournisseurId=f (text/csv)
  G->>P: perimetre(CHARGER) — FOURNISSEUR(f')
  G->>G: f ≠ f' ⇒ 403 tarification.portee.refusee (avant toute lecture du fichier)
  G->>G: suite inchangée (VF-03)
```

### Domaine et application

- `tarification.domaine.valeur.PerimetreTarification` (interface scellée, pure) : `ToutLeTenant`, `DuFournisseur(FournisseurId)`,
  `DesSites(Set<SiteId>)` (non vide) ; `estToutLeTenant()`, `nature()` (`TENANT`, `FOURNISSEUR`, `SITES`).
- `PorteeTarification.perimetre(permission)` : rend le périmètre ou lève `TarificationHorsPortee` ; `exiger(permission)` exige
  `ToutLeTenant` (écritures).
- `tarification.application.service.VisibiliteTarification` : fournisseurs visibles (`Optional.empty()` = tous) et sites visibles
  des contrats (le fournisseur : 403) ; contrôle d'une liste ou d'un contrat lu (hors périmètre ⇒ introuvable).
- `CriteresListesPrix` et `CriteresContrats` reçoivent le filtre de périmètre ; `ResumeQuarantaine.resume(tenant, fournisseurs)`.
- `ContratLecture.fournisseursDesservant(tenant, sites, jour)` : une requête `DISTINCT` sur `contrat` ⋈ `site_contrat`.
- `commun.application.vue.PermissionsEffectivesVue` porte `fournisseur` (vide sauf rattachement à un fournisseur) ;
  `PorteeUtilisateur.fournisseurRattache()` le publie (UUID textuel, règle des ports sans UUID brut).
- `identite.application.port.OrganisationsPartenaires.estFournisseur(tenant, organisation)` : nature lue par le port publié
  `organisation.RepertoirePartenaires`.

### Données

Aucune table nouvelle. Index ajouté pour CA-8 : `site_contrat (locataire_id, site_id)` (la clé primaire commence par le contrat).

### Contrat

Aucune route nouvelle. `GET /api/v1/tarification/references` rend en plus `perimetre` (`TENANT`, `FOURNISSEUR`, `SITES`).
Codes d'erreur inchangés (`tarification.portee.refusee` 403, `tarification.liste.introuvable` et
`tarification.contrat.introuvable` 404).

### Grille OWASP

| Risque | Traitement |
|---|---|
| A01 / API1 (BOLA) | Une liste ou un contrat hors périmètre rend 404 comme un autre tenant ; les filtres de page sont appliqués en base (jamais après pagination). |
| A01 / API5 (fonction) | Écritures de la conseillère : périmètre « tout le tenant » exigé ; chargement d'un autre fournisseur : 403 avant la lecture du fichier. |
| A01 (escalade) | Le fournisseur rattaché vient de l'appartenance lue en base à chaque requête, jamais du jeton ; l'utilisateur rattaché n'administre pas les accès (ADR 0107). |
| A04 (conception) | Échec fermé conservé : aucun site et aucun fournisseur ⇒ 403. |
| A09 | Aucun journal nouveau ; le refus est rendu par `TraitementErreursController`. |

## Essais

| Niveau | Essai |
|---|---|
| Unitaire (domaine) | `PerimetreTarificationTest` (natures, sites non vides). |
| Unitaire (application) | `PerimetresTarificationTest` : gestionnaires de lecture et de chargement sous les trois périmètres (visibilité comprise) ; `ChargerListePrixGestionnaireTest`, `PorteeTarificationAdaptateurTest` (échec fermé) ; `ResoudrePermissionsTest` (fournisseur rattaché). |
| Contrat | `FournisseursDesservantAdaptateurTest` (PostgreSQL), `OrganisationsPartenairesContrat.estFournisseur`, `PorteeUtilisateurJetonAdaptateurTest`. |
| Intégration (PostgreSQL) | Contrôleurs de la tarification avec un jeton de fournisseur et de chef de site (pages filtrées, 404, 403). |
| BDD | `27-portee-tarification.md`. |
| Client | Vitest + axe-core : règle `capacites` (domaine), page « Prix et contrats » sous les trois périmètres, liste de prix (fournisseur) et contrat (chef de site) sans écriture. |
| E2E | `vf03b-portee-tarification.spec.ts` piloté par `vf03b-portee-tarification.json` : fournisseur (ses listes, chargement, contrats absents), chef de site (prix de ses sites). |

## Résultats

- Serveur : 426 essais ciblés (tarification, identité, ArchUnit, conventions, OpenAPI) verts ; Checkstyle à 0.
- BDD : 212 scénarios verts, dont les 12 de `27-portee-tarification.md`.
- Client : 103 essais de la tarification verts, parité fr-CA / en-CA, ESLint et `tsc` à 0.
- E2E : `vf03b-portee-tarification` et `vf03-prix-contrats` aux 4 largeurs, 44 essais verts (axe-core à 0, sans superposition).
- Aucune route nouvelle. Plan JMeter `vf03-prix-contrats` : deux groupes « périmètre » (fournisseur, chef de site ; jeu
  « volume » tarification volume-003) ; SLO des références et des listes complétés. Matrice d'accès du pentest (permission par
  route) inchangée ; l'isolement par objet (BOLA) est couvert par les essais d'intégration et le BDD 27.

### Plans d'exécution (PostgreSQL 17, 2 000 contrats à 3 sites, 3 000 listes de prix dans le tenant)

| Requête | Plan | Temps |
|---|---|---|
| Fournisseurs des contrats non échus de deux sites (`DESSERVANT`) | `Bitmap Index Scan` sur `site_contrat_site_ix`, `Hash Semi Join` sur `contrat` | 0,49 ms |
| Page des contrats de deux sites (`exists … site_contrat`) | idem, tri des 40 contrats retenus | 0,73 ms |
| Page des listes de trois fournisseurs (`fournisseur_id IN`) | `Bitmap Index Scan` sur `liste_prix_fournisseur_ix` | 0,46 ms |

### Revue (gardien-architecture) — suites données

- Port `PorteeTarification` : une permission non détenue par un fournisseur rattaché lève `TarificationHorsPortee`
  (`PorteeUtilisateur.detient`).
- `ListerLignesPrixGestionnaire` n'instancie plus de gestionnaire : `VisibiliteTarification.liste` ; la portée est exigée avant
  la validation du statut.
- Suite de contrat `FournisseursDesservantContrat`, exécutée contre PostgreSQL et contre le double de lecture.
- Essais scindés : un comportement par essai ; essais d'intégration ajoutés pour la page vide des contrats d'un autre site et
  le résumé de quarantaine filtré.
- Écran : la lecture du périmètre est annoncée (`role="status"`).
- Retenus (mineurs) : périmètre en `String` dans la vue, nature comparée par chaîne dans `identite`, port étroit
  `FournisseursDesSites`, règle ArchUnit « tout port de lecture d'un module à sites reçoit la portée » (ADR 0107).

## Points ouverts

- Les **contrats du fournisseur** (lecture de ses contrats et prix convenus) relèvent de son portail (VF-09).
- Un **chef de site sans contrat** sur ses sites voit des pages vides : c'est voulu (aucun prix ne le concerne).
