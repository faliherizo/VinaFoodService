# VF-01c — Portée d'organisation : rattachement des utilisateurs aux organisations partenaires

| | |
|---|---|
| Exigences | EF-52 (données propres au prestataire), ENF-11 (moindre privilège), ENF-24 (isolement) |
| Modules | `identite` (rattachement, résolution de la portée), `organisation` (port publié des partenaires), `commun` (portée effective) |
| Dépend de | VF-01b |
| Décision | [ADR 0101](../adr/0101-portee-d-organisation-donneur-prestataire-fournisseur.md), [ADR 0107](../adr/0107-portee-d-organisation-restriction-des-permissions-effectives.md) |

## Récit

En tant qu'**administratrice du donneur d'ordre**, je rattache un utilisateur à l'organisation partenaire pour laquelle il
travaille. Un chef ou un gérant d'un **prestataire** ne voit et n'agit alors que sur les sites où son organisation est
affectée, à la date du jour ; un utilisateur d'un **fournisseur** n'a aucun site. Sans rattachement, l'utilisateur relève
du donneur d'ordre et garde la portée de ses rôles.

## Critères d'acceptation

| # | Critère |
|---|---|
| CA-1 | L'administratrice rattache un utilisateur du tenant à une organisation partenaire du tenant, ou l'en détache (il relève alors du donneur d'ordre). Un utilisateur ou un partenaire inconnu, ou d'un autre tenant, rend 404. |
| CA-2 | Le rattachement d'un utilisateur se lit (`organisation.lire` n'est pas requis : `identite.lire`). |
| CA-3 | Pour un utilisateur rattaché à un **prestataire**, chaque permission ne vaut que sur les sites où ce prestataire a une affectation **en cours** à la date du jour, à l'intersection de la portée de ses rôles (MT-07). Une lecture filtrée par site ne rend que ces sites ; une action sur un autre site rend 404. |
| CA-4 | Pour un utilisateur rattaché à un **fournisseur**, aucune permission ne vaut sur un site (ses articles, prix et commandes viendront avec VF-03 et VF-09). |
| CA-5 | La portée est résolue côté serveur à **chaque requête**, jamais lue du jeton : une affectation qui se termine retire l'accès au site dès son jour de fin, sans nouvelle connexion. |
| CA-6 | Chaque rattachement et détachement est consigné au journal de configuration. |
| CA-9 | Un utilisateur rattaché perd les permissions d'administration des accès (`identite.*`) : il ne peut ni se détacher ni s'attribuer un rôle (ADR 0107). |
| CA-7 | Écran « Utilisateurs et rôles » : par utilisateur, « Organisation de … » ouvre une modale qui montre l'organisation actuelle et permet d'en choisir une autre ou de revenir au donneur d'ordre ; WCAG 2.2 AA, 4 largeurs, cibles ≥ 44 px. |
| CA-8 | Démonstration : un utilisateur de démonstration est rattaché au prestataire CUISINE-BOREALE. |

Hors périmètre :
- politique RLS supplémentaire `app.sites` (défense en profondeur, ADR 0101) : aucune table métier ne porte encore de
  `site_id` ; elle viendra avec la première (contingents, VF-07) ;
- portée propre au fournisseur (ses articles, prix, commandes) : VF-03 et VF-09 ;
- rattachement par l'annuaire ou SCIM : VF-26.

## Conception

### Séquence — résoudre les permissions d'un utilisateur rattaché

```mermaid
sequenceDiagram
  participant F as ConvertisseurJeton
  participant G as ResoudrePermissionsGestionnaire
  participant A as AccesLecture
  participant R as AppartenanceOrganisationLecture
  participant O as OrganisationsPartenaires (ACL → RepertoirePartenaires)
  F->>G: traiter(locataire, sujet)
  G->>A: permissionsDe(locataire, sujet) — rôles et portée MT-07
  G->>R: organisationDuSujet(locataire, sujet)
  alt rattaché
    G->>O: sitesDesservis(locataire, partenaire, aujourd'hui)
    G->>G: effectives.sans(identite.*).restreintesA(sites)
  end
  G-->>F: PermissionsEffectivesVue
```

### Données

```mermaid
erDiagram
  UTILISATEUR ||--o| APPARTENANCE_ORGANISATION : "travaille pour"
  APPARTENANCE_ORGANISATION { uuid locataire_id uuid utilisateur_id uuid partenaire_id timestamptz modifie_le }
```

Fichier Liquibase `identite/appartenance-organisation.sql` (`vf01c-appartenance-organisation`, `demo-vf01c-appartenance`) :
clé `(locataire_id, utilisateur_id)`, clé étrangère composite vers `identite.utilisateur`, RLS forcée ; le partenaire est
vérifié par le port publié d'`organisation` (aucune clé étrangère entre modules). « Appartenance » plutôt que
« rattachement » : ce dernier terme désigne déjà le lien entre un compte et une identité externe (MT-12 a).

Démonstration : rôle `chef-cuisine` (`organisation.lire`, tout le tenant), utilisatrice `cheffe-boreale` rattachée à
CUISINE-BOREALE (affecté au seul DEMO-CAMP) ; profil de connexion « cheffe-prestataire » (`application-local.yml`).

### Composants

| Couche | Élément |
|---|---|
| `organisation` (publié) | `RepertoirePartenaires` : `partenaire(locataire, id)`, `sitesDesservis(locataire, id)` (identifiant textuel, mal formé → vide) ; adaptateur sur `PartenaireLecture.sitesDesservis(…, aujourdhui)` (requête dédiée `SITES_DESSERVIS`, fin exclue) |
| `identite` domaine | `AppartenanceOrganisation`, `OrganisationPartenaireId` (400 `identite.organisation.requise` si absent), `AppartenanceOrganisationRepository`, `OrganisationPartenaireIntrouvable` (404) |
| `identite` application | `DefinirOrganisationUtilisateurGestionnaire` (`identite.appartenance.definir`) et `RetirerOrganisationUtilisateurGestionnaire` (`identite.appartenance.retirer`), objet : l'utilisateur ; `LireOrganisationUtilisateurGestionnaire` (port de lecture `AccesLecture`) ; ports `AppartenanceOrganisationLecture` et `OrganisationsPartenaires` (couche anticorruption) ; `ResoudrePermissionsGestionnaire` retire `identite.*` puis applique `restreintesA` |
| `identite` infrastructure | `AppartenanceOrganisationJpa`, `AppartenanceOrganisationDepot` (requêtes natives, upsert), `AppartenanceOrganisationRepositoryAdaptateur`, `OrganisationsPartenairesAdaptateur` |
| API | `OrganisationUtilisateurController`, routes dans `ReglesAccesIdentite` |
| Client | `ModaleOrganisation` (« Organisation de … »), `AccesGateway.listerOrganisations / lireOrganisation / definirOrganisation / retirerOrganisation` |

Coût : la résolution des permissions lit, à chaque requête authentifiée, l'appartenance de l'utilisateur (clé primaire), et
les sites desservis s'il est rattaché (index `affectation_site_partenaire_ix`).

### Contrat

| Route | Permission | Corps / réponse |
|---|---|---|
| `GET /api/v1/acces/utilisateurs/{id}/organisation` | `identite.lire` | `{partenaireId}` (nul : donneur d'ordre) ; 404 utilisateur inconnu |
| `PUT /api/v1/acces/utilisateurs/{id}/organisation` | `identite.administrer` | `{partenaireId}` → 204 ; 400 champ manquant ; 404 utilisateur ou partenaire inconnu |
| `DELETE /api/v1/acces/utilisateurs/{id}/organisation` | `identite.administrer` | → 204 (sans effet s'il n'était pas rattaché) ; 404 utilisateur inconnu |

La modale liste les organisations par `GET /api/v1/organisations-partenaires`, qui exige `organisation.lire` : une
administratrice des accès sans cette permission voit la liste vide (le rattachement existant reste lisible et
retirable). La matrice des opérations par rôle le note.

### Règle de portée

`PermissionsEffectivesVue.restreintesA(sites)` : chaque permission détenue, quelle que soit sa portée, ne vaut plus que sur
`sites` (tout le tenant → `sites` ; certaines installations → leur intersection avec `sites`). La permission reste
« détenue » (la route s'appelle) ; les lectures filtrées par site ne rendent rien hors de `sites`.

`sans(identite.*)` : un utilisateur d'un partenaire n'administre jamais les accès du tenant, sinon il pourrait se
détacher et retrouver la portée de ses rôles ([ADR 0107](../adr/0107-portee-d-organisation-restriction-des-permissions-effectives.md)).

### Grille OWASP

| Risque | Réponse |
|---|---|
| A01 Contrôle d'accès | Portée résolue côté serveur à chaque requête (jamais du jeton) ; échec fermé (partenaire introuvable → aucun site) ; routes déclarées dans `ReglesAccesIdentite` ; utilisateur et partenaire chargés dans le tenant (404 sinon). |
| A04 Conception | Restriction dans `PermissionsEffectivesVue` (une seule règle) ; la nature du partenaire décide de la portée, jamais un rôle. |
| A09 Journalisation | Rattachement et détachement au journal de configuration ; aucun renseignement personnel. |

## Essais

| Niveau | Essai |
|---|---|
| Unitaire | `PermissionsEffectivesVueTest` : restriction (tout le tenant, installations, intersection vide). |
| Unitaire | `OrganisationUtilisateurTest` (commandes, lecture, 404, 400) et `ResoudrePermissionsTest` (prestataire, fournisseur ou partenaire disparu, administrateur initial rattaché, non rattaché, retrait de `identite.*`). |
| Contrat | `AppartenanceOrganisationContrat` (doublure et PostgreSQL), `OrganisationsPartenairesContrat` (doublure et module organisation réel), `PartenaireLectureContrat.sitesDesservis` (fin exclue). |
| Intégration | `OrganisationUtilisateurControllerTest` : rattachement, 400, 404 (utilisateur, partenaire, autre tenant), 403, journal ; de bout en bout, une cheffe rattachée ne lit que le site de son prestataire, le perd le jour de fin, n'a aucun site pour un fournisseur et retrouve sa portée une fois détachée ; une action sur un site non desservi rend 404, sur le site desservi 201 ; se détacher soi-même rend 403. `RepertoirePartenairesAdaptateurTest`. |
| BDD | `19-portee-organisation.md` (12 scénarios). |
| E2E | `vf01c-portee-organisation.spec.ts` : rattacher par la modale puis ne lire que le site du prestataire ; détacher par la modale ; axe-core, 4 largeurs. |
| Performance | MT-07 : rattacher, lire, détacher (`perf/plans/mt07.jmx`) ; SLO dans `sli-slo-sla.md`. |

## Écran — maquette 23-administration

L'écran « Accès et rôles » n'a pas de maquette dédiée (fiche 23 : « Pas de nouvelle maquette ») ; la fiche nomme désormais
l'action « Organisation de … » et sa modale. La fiche 03 renvoie à cette story pour la portée des utilisateurs d'un
prestataire.

| Écart | Justification |
|---|---|
| Choix par une liste déroulante dont l'option vide est « le donneur d'ordre » | Une seule commande couvre rattacher, changer et détacher (CA-1) ; l'option vide dit en toutes lettres ce que signifie l'absence d'organisation. |
| Organisation actuelle écrite avant le champ (« Organisation actuelle : … ») | L'état courant reste lisible même si le champ est modifié avant l'envoi ; une organisation disparue est signalée comme telle. |
