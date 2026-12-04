# VF-01d — Modification d'un site sous verrou optimiste ; fermeture qui termine les affectations

| | |
|---|---|
| Exigences | EF-61 (paramètres de l'organisation), ENF-05 (intégrité des données de configuration), ENF-24 (isolement) |
| Modules | `organisation` |
| Dépend de | VF-01a, VF-01b |
| Décision | [ADR 0040](../adr/0040-edition-concurrente-verrou-optimiste.md) (verrou optimiste) ; aucune nouvelle décision structurante |

## Récit

En tant qu'**administratrice du donneur d'ordre**, je corrige un site : je le renomme, je le rattache à une autre région,
j'ajuste sa capacité ou son fuseau horaire. Si une collègue l'a modifié pendant que j'avais la fiche ouverte, je le sais,
je vois qui, et je ne l'écrase pas. Quand je ferme un site, les affectations des prestataires qui y sont encore ouvertes se
terminent à la date de fermeture.

## Critères d'acceptation

| # | Critère |
|---|---|
| CA-1 | Un site ouvert se modifie : nom, fuseau horaire (obligatoire), région et capacité (facultatives : absentes, elles sont retirées). Le code, le type et la période ne se modifient pas. Chaque champ invalide est nommé (400). |
| CA-2 | La lecture d'un site rend sa version (`ETag`) ; la modification exige la version lue (`If-Match`, 428 sinon) et la refuse si une autre a été enregistrée entre-temps (409 nommant l'auteur et l'instant) ; rien n'est écrit (ADR 0040). |
| CA-3 | Un site fermé (date de fermeture fixée) ne se modifie plus : 422 `organisation.installation.fermee`. |
| CA-4 | La fermeture d'un site termine à sa date les affectations encore ouvertes ; elle est refusée (422 `organisation.installation.affectations-au-dela`) si une affectation commence à cette date ou après, ou se termine après. La fermeture fait avancer la version du site. |
| CA-5 | Une affectation à un site dont la fermeture est fixée ne la dépasse pas : 422 `organisation.affectation.apres-fermeture` pour une affectation sans fin ou se terminant après. |
| CA-6 | La modification est consignée au journal de configuration (`organisation.installation.modifier`). Un site hors de la portée de l'utilisateur ou d'un autre tenant rend 404 ; la modification exige `organisation.administrer`. |
| CA-7 | Écran « Sites et lieux de stockage » : « Modifier … » sur chaque site ouvert ouvre une modale préremplie ; conflit nommé avec « Recharger la version courante », saisie conservée ; WCAG 2.2 AA, 4 largeurs, cibles ≥ 44 px. |

Hors périmètre :
- course entre une affectation et une fermeture simultanées (deux transactions concurrentes) : même dette que le
  chevauchement des affectations (VF-01b), à traiter par verrou du site quand le volume le justifiera ;
- réouverture d'un site fermé : aucune exigence.

## Conception

### Séquence — modifier un site

```mermaid
sequenceDiagram
  participant C as EditionInstallationController
  participant G as ModifierInstallationGestionnaire
  participant P as PorteeUtilisateur
  participant R as InstallationRepository
  C->>C: VersionTraducteur.versionLue(If-Match) — 428 / 400
  C->>G: traiter(ModifierInstallationCommande)
  G->>R: charger(locataire, site) — 404
  G->>P: autorise(organisation.administrer, site) — 404 hors portée
  G->>G: valider nom, fuseau, région, capacité (400)
  G->>G: installation.modifier(réglage, Modification(versionLue, auteur, maintenant)) — 422 fermé, 409 version
  G->>R: mettreAJour(installation, versionLue) — UPDATE … WHERE version = :versionLue
  R-->>G: 0 ligne → relecture : 409 (auteur courant) ou 404
  G-->>C: nouvelle version → 204 + ETag
```

### Séquence — fermer un site

`FermerInstallationGestionnaire` charge le site (404 hors portée), `installation.fermer(date, modification)` vérifie
d'abord l'invariant de l'agrégat (site déjà fermé : 422 `organisation.installation.fermee`) et fait avancer la version ;
`FermetureSite.affectationsATerminer(date, affectations du site)` refuse ou rend les affectations ouvertes à terminer ; le
site et les affectations terminées sont écrits dans la même transaction (intercepteur du journal de configuration).

`Installation` porte désormais un nom et une révision mutables (agrégat modifiable) ; le code, le type et la période restent
fixés à la création, la période ne changeant que par `fermer`.

### Données

```mermaid
erDiagram
  INSTALLATION { uuid locataire_id uuid id bigint version varchar modifie_par timestamptz modifie_le }
```

Fichier Liquibase `organisation/revision-installation.sql` (`vinafood:organisation:008-revision-installation`) : colonnes
`version` (défaut 0, contrainte ≥ 0), `modifie_par`, `modifie_le` ; les sites existants naissent à la version 0.

### Composants

| Couche | Élément |
|---|---|
| Domaine | `ReglageSite`, `CleInstallation` ; `Installation.modifier` et `fermer` font avancer la `Revision` ; service `FermetureSite` ; exceptions `FermetureRefusee`, `AffectationRefusee.APRES_FERMETURE` ; `OrganisationPartenaire.affecter` refuse de dépasser la fermeture |
| Application | `ModifierInstallationCommande` / `…Gestionnaire` (journal `organisation.installation.modifier`), `LireInstallationRequete` / `…Gestionnaire`, `FermerInstallationGestionnaire` (termine les affectations) ; `InstallationVue.version` |
| Infrastructure | mise à jour conditionnelle `MISE_A_JOUR_INSTALLATION`, `AFFECTATIONS_DU_SITE` |
| API | `EditionInstallationController` : `GET` (ETag) et `PUT` (If-Match) ; routes dans `ReglesAccesOrganisation` |
| Client | `ModaleModificationInstallation`, `RappelSiteCourant`, `useModifierInstallation`, `useRechargerInstallation` ; `OrganisationGateway.lireInstallation / modifierInstallation` |

### Contrat

| Route | Permission | Corps / réponse |
|---|---|---|
| `GET /api/v1/installations/{id}` | `organisation.lire` | site et `version`, en-tête `ETag` ; 404 inconnu, hors portée ou autre tenant |
| `PUT /api/v1/installations/{id}` | `organisation.administrer` | `If-Match` ; `{nom, fuseau, regionId?, capacite?}` → 204 + `ETag` ; 400 champ, 404, 409 version dépassée, 422 site fermé, 428 sans version |
| `POST /api/v1/installations/{id}/fermeture` | `organisation.administrer` | inchangée ; 422 `organisation.installation.affectations-au-dela` |
| `POST /api/v1/organisations-partenaires/{id}/affectations` | `organisation.administrer` | inchangée ; 422 `organisation.affectation.apres-fermeture` |

### Grille OWASP

| Risque | Réponse |
|---|---|
| A01 Contrôle d'accès | Routes déclarées dans `ReglesAccesOrganisation` ; portée d'organisation vérifiée avant le chargement (404) ; tenant du jeton, RLS forcée. |
| A04 Conception | Verrou optimiste : écriture conditionnelle sur la version lue, jamais « dernier qui écrit gagne » ; règles de fermeture dans le domaine. |
| A08 Intégrité | Étiquette forte exigée en `If-Match` (étiquette faible refusée) ; le site et ses affectations terminées sont écrits dans une seule transaction. |
| A09 Journalisation | Modification au journal de configuration ; le 409 nomme l'auteur par son nom affiché, sans autre renseignement personnel. |

## Essais

| Niveau | Essai |
|---|---|
| Unitaire | `OrganisationDomaineTest` (modifier, site fermé, version), `PartenairesDomaineTest` (au-delà de la fermeture), `FermetureSiteTest`, `ModificationSiteTest` (portée, site déjà fermé), `LectureSiteTest` (portée de lecture), `CommandesOrganisationTest`. |
| Contrat | `InstallationRepositoryContrat` (réglage enregistré, version dépassée, site absent) et `PartenaireRepositoryContrat.duSite`, contre la doublure et PostgreSQL. |
| Intégration | `EditionInstallationControllerTest` : lecture et ETag, modification, journal de configuration, 400, 404 (autre tenant), 409 nommant l'auteur, 422, 428, 403, fermeture qui termine ou refuse. |
| BDD | `22-modification-site.md` (13 scénarios). |
| Client | `ModaleModificationInstallation.test.tsx` (préremplissage, enregistrement, validation, site fermé, conflit, rechargement, axe-core) ; refus de fermeture (`PageInstallations`) et d'affectation au-delà de la fermeture (`PagePartenaires`) expliqués ; passerelle, mappeur, règles du modèle. |
| E2E | `vf01d-modification-site.spec.ts` : modification par la modale ; conflit puis rechargement ; fermeture qui termine l'affectation ; axe-core ; 4 largeurs par `ecrans.spec.ts`. |
| Performance | MT-03 : `GET` puis `PUT /api/v1/installations/{id}` (`perf/plans/mt03.jmx`) ; SLO dans `sli-slo-sla.md`. |

## Écran — maquette 03-structure

| Écart | Justification |
|---|---|
| Bouton de ligne « Modifier » ajouté avant « Lieux » et « Fermer » (maquette mise à jour) | La modification n'était pas dessinée ; elle suit le modèle des catalogues (modale préremplie, conflit nommé, rechargement). Les colonnes de la maquette sont resserrées pour que les trois commandes tiennent à 1280 px. |
| Le code, le type et la période ne figurent pas dans la modale | Le code identifie le site pour les équipes ; la période ne change que par la fermeture (CA-1). Le titre de la modale nomme le code. |
