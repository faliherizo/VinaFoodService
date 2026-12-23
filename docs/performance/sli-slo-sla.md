# SLI, SLO et SLA — plateforme VinaFoodService

> **Statut : proposition de l'éditeur, à valider par le client.**
> Le Devis fixe les délais du soutien (DV-3.4 à DV-3.7) et l'usage sur un réseau étendu à 25 ms de latence (DV-5.11, ENF-17 du
> [dossier d'analyse](../dossier-analyse/02_exigences/02_exigences_non_fonctionnelles.md)), mais aucun
> objectif chiffré de temps de réponse ni de disponibilité : ceux-ci sont proposés par l'éditeur.
>
> Le tableau §3 couvre les opérations du **socle** hérité de la plateforme (modules conservés). Les opérations des modules
> d'antibiogouvernance (`pharmacie`, `microbiologie`, `consommation`, `decision`, `suivi`, `intervention`, `rapport`) y entreront
> avec leur code : `ContratApiDocumentationTest` exige une ligne par opération de l'OpenAPI. Les mesures consignées ont été
> prises sur le socle avant la séparation ; les plans JMeter (`st13`, `mt03`…) sont décrits dans [`perf/`](../../perf/README.md).

## 1. Indicateurs (SLI)

| SLI | Mesure | Source |
|---|---|---|
| Latence | p95 et p99 de `http.server.requests` par route et par tenant | Micrometer (actuator, non exposé publiquement) |
| Erreurs | Taux de réponses 5xx par route | Micrometer |
| Disponibilité | Part des minutes où la sonde `/actuator/health` répond 200 | Supervision externe |

## 2. Classes d'opération

| Classe | Nature | SLO p95 | SLO p99 | SLA (contractuel proposé) |
|---|---|---:|---:|---|
| L1 | Lecture unitaire (fiche, démasquage) | 150 ms | 400 ms | p95 ≤ 300 ms |
| L2 | Liste, recherche paginée, référentiel borné | 300 ms | 800 ms | p95 ≤ 600 ms |
| L3 | Lecture composée bornée (ligne du temps, ENF-24, ADR 0050) | 1 s | 2 s | p95 ≤ 1 s |
| E1 | Écriture (création, activation) | 500 ms | 1 s | p95 ≤ 1 s |
| T1 | Traitement analytique borné (dossier de preuves, rapport ad hoc) | 5 s | 10 s | p95 ≤ 10 s |
| T1 | Traitement lourd (export, calcul d'indicateurs) | 2 s | 5 s | p95 ≤ 4 s |
| X1 | Export complet en flux (portabilité, plan `mt09`) : premier octet, puis débit proportionnel au volume | 2 s | 5 s | archive d'un tenant de 500 000 patients ≤ 15 min (à mesurer) |

Disponibilité : SLO et SLA **99,9 % par mois civil, 24/7** (minimum de l'appel, CI §8 ; ENF-13), mesurée par la sonde externe
(VF-33, [catalogue des alertes](../exploitation/catalogue-alertes.md)). Erreurs 5xx < 0,1 % (budget d'erreurs du SLO).
Les SLO s'évaluent sur un jeu de données de **volume** (≥ 500 000 patients par tenant, 3 tenants), jamais sur une base vide.

## 3. Engagements par opération

Chaque opération de l'OpenAPI a une ligne ici : `ContratApiDocumentationTest` (backend) échoue sinon.

| Opération | Classe | SLO p95 | Statut de mesure (p95 mesuré) |
|---|---|---:|---|
| `GET /api/v1/referentiels/types-identifiant` | L2 | 300 ms | 1 util. : 180 ms ✔ · nominal : 515 ms ✘ (poste saturé) |
| `POST /api/v1/referentiels/types-identifiant` | E1 | 500 ms | 1 util. : 186 ms ✔ · nominal : 950 ms ✘ (poste saturé) |
| `POST /api/v1/referentiels/types-identifiant/{id}/activation` | E1 | 500 ms | 1 util. : 241 ms ✔ · nominal : 910 ms ✘ (poste saturé) |
| `POST /api/v1/referentiels/types-identifiant/{id}/desactivation` | E1 | 500 ms | 1 util. : 210 ms ✔ · nominal : 960 ms ✘ (poste saturé) |
| `POST /api/v1/patients` | E1 | 500 ms | 1 util. : 266 ms ✔ · nominal : 1 387 ms ✘ (poste saturé) |
| `GET /api/v1/patients/{id}` | L1 | 150 ms | 1 util. : 146 ms ✔ · nominal : 552 ms ✘ (poste saturé) |
| `POST /api/v1/patients/recherches` | L2 | 300 ms | 1 util. : 172 ms ✔ · nominal : 642 ms ✘ (poste saturé) — était 22 s avant correctif |
| `POST /api/v1/patients/{id}/identifiants/{identifiantId}/demasquage` | E1 | 500 ms | 1 util. : 265 ms ✔ · nominal : 982 ms ✘ (poste saturé) |
| `GET /api/v1/parcours/sejours` | L2 | 300 ms | à mesurer (fin de semaine) — séjours d'une installation, filtres et tri par durée |
| `GET /api/v1/patients/parametres` | L2 | 300 ms | à mesurer (fin de semaine) — catalogue des sexes et ses valeurs |
| `POST /api/v1/referentiels/designations` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 2 éch.) : p95 31 ms ✔ — catalogue désigné pour un rôle d'un module |
| `GET /api/v1/plateforme/locataires` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/plateforme/locataires/{id}` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/locataires` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/locataires/{id}/suspension` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/locataires/{id}/reactivation` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/acces/permissions` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/acces/roles` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 106 éch.) : p95 123 ms ✔ · charge 100 util. (`vf34-charge`, 212 éch.) : p95 78 ms ✔ |
| `POST /api/v1/acces/roles` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/acces/utilisateurs` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 107 éch.) : p95 114 ms ✔ · charge 100 util. (`vf34-charge`, 213 éch.) : p95 82 ms ✔ |
| `POST /api/v1/acces/utilisateurs` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/acces/utilisateurs/{id}/desactivation` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/acces/utilisateurs/{id}/reactivation` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/acces/utilisateurs/{id}/attributions` | L2 | 300 ms | à mesurer (fin de semaine) |
| `POST /api/v1/acces/utilisateurs/{id}/attributions` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/acces/utilisateurs/{id}/attributions/{attributionId}/retrait` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/acces/utilisateurs/{id}/identites` | L2 | 300 ms | à mesurer (fin de semaine) |
| `POST /api/v1/acces/utilisateurs/{id}/identites` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/acces/utilisateurs/{id}/identites/{identiteId}/retrait` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/acces/utilisateurs/{id}/organisation` | L1 | 150 ms | à mesurer (fin de semaine) — organisation partenaire de l'utilisateur (VF-01c) |
| `PUT /api/v1/acces/utilisateurs/{id}/organisation` | E1 | 500 ms | à mesurer (fin de semaine) — rattachement, journal de configuration (VF-01c) |
| `DELETE /api/v1/acces/utilisateurs/{id}/organisation` | E1 | 500 ms | à mesurer (fin de semaine) — détachement (VF-01c) |
| `POST /api/v1/acces/utilisateurs/{id}/invitation` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/acces/session` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/acces/session` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/connexion/session` | L1 | 150 ms | à mesurer (fin de semaine) — à chaque ouverture de session |
| `GET /api/v1/connexion/compte` | L1 | 150 ms | à mesurer (fin de semaine) — au retour du fournisseur d'identité |
| `POST /api/v1/connexion/invitation` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/connexion/organisations` | L1 | 150 ms | à mesurer (fin de semaine) — public, débit limité par le client Web |
| `GET /api/v1/connexion/organisations/{code}` | L1 | 150 ms | à mesurer (fin de semaine) — public, débit limité par le client Web |
| `GET /api/v1/acces/connexion-locale` | L1 | 150 ms | à mesurer (fin de semaine) — VM-02 |
| `POST /api/v1/acces/connexion-locale` | E1 | 500 ms | à mesurer (fin de semaine) — VM-02 |
| `POST /api/v1/acces/utilisateurs/{id}/compte-local` | E1 | 500 ms | à mesurer (fin de semaine) — VM-02, courriel envoyé hors requête |
| `POST /api/v1/connexion/locale/sessions` | E1 | 500 ms | à mesurer (fin de semaine) — VM-02, public ; coût dominé par Argon2id (≈ 50 ms, voulu) ; débit limité par le WAF |
| `POST /api/v1/connexion/locale/reinitialisations` | E1 | 500 ms | à mesurer (fin de semaine) — VM-02, public, 202 toujours ; courriel envoyé hors requête |
| `POST /api/v1/connexion/locale/mot-de-passe` | E1 | 500 ms | à mesurer (fin de semaine) — VM-02, public ; Argon2id |
| `GET /api/v1/connexion/locale/politique` | L1 | 150 ms | à mesurer (fin de semaine) — VM-02, public |
| `POST /api/v1/connexion/locale/renouvellement` | E1 | 500 ms | à mesurer (fin de semaine) — VM-02, session locale ; aucun Argon2id |
| `POST /api/v1/connexion/locale/deconnexion` | E1 | 500 ms | à mesurer (fin de semaine) — VM-02, session locale ; ferme toutes les sessions du compte |
| `GET /api/v1/connexion/modes` | L1 | 150 ms | à mesurer (plan `vm06`, fin de semaine) — VM-06, public ; deux lectures par tenant |
| `POST /api/v1/connexion/annuaire/sessions` | E1 | 800 ms | à mesurer (plan `vm06`, fin de semaine) — VM-06, public ; trois liaisons LDAPS (service, personne, groupes) par le tunnel, délais 3 s / 5 s, liaisons bornées par instance ; refus : Argon2id factice |
| `POST /api/v1/connexion/second-facteur` | E1 | 300 ms | à mesurer (plan `vm06`, fin de semaine) — VM-06, public ; défi et second facteur relus verrouillés, HMAC-SHA-1, AES-GCM |
| `POST /api/v1/connexion/second-facteur/enrolement` | E1 | 300 ms | à mesurer (fin de semaine) — VM-06, session de la plateforme ; QR produit par l'API (version ≤ 10) |
| `POST /api/v1/connexion/second-facteur/enrolement/confirmation` | E1 | 300 ms | à mesurer (fin de semaine) — VM-06, session de la plateforme ; 10 codes de secours hachés |
| `GET /api/v1/connexion/second-facteur` | L1 | 150 ms | à mesurer (fin de semaine) — VM-06, session de la plateforme |
| `GET /api/v1/acces/annuaire` | L1 | 150 ms | à mesurer (plan `vm06`, fin de semaine) — VM-06, `ETag` |
| `PUT /api/v1/acces/annuaire` | E1 | 300 ms | à mesurer (fin de semaine) — VM-06, `If-Match`, journal de configuration |
| `GET /api/v1/acces/annuaire/groupes` | L1 | 150 ms | à mesurer (plan `vm06`, fin de semaine) — VM-06, paginé |
| `POST /api/v1/acces/annuaire/groupes` | E1 | 300 ms | à mesurer (fin de semaine) — VM-06, journal de configuration |
| `DELETE /api/v1/acces/annuaire/groupes/{id}` | E1 | 300 ms | à mesurer (fin de semaine) — VM-06, journal de configuration |
| `GET /api/v1/acces/reseaux-internes` | L1 | 150 ms | à mesurer (plan `vm06`, fin de semaine) — VM-06, paginé |
| `POST /api/v1/acces/reseaux-internes` | E1 | 300 ms | à mesurer (fin de semaine) — VM-06, journal de configuration |
| `DELETE /api/v1/acces/reseaux-internes/{id}` | E1 | 300 ms | à mesurer (fin de semaine) — VM-06, journal de configuration |
| `DELETE /api/v1/acces/utilisateurs/{id}/second-facteur` | E1 | 300 ms | à mesurer (fin de semaine) — VM-06, journal des accès |
| `GET /api/v1/acces/journal-acces` | L1 | 150 ms | à mesurer (plan `vm06`, fin de semaine) — VM-06, paginé, du plus récent au plus ancien |
| `GET /api/v1/acces/scim` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 922 éch.) : p95 76 ms ✔ — VF-26, état du jeton SCIM, jamais sa valeur |
| `POST /api/v1/acces/scim/jeton` | E1 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 1 éch.) : p95 58 ms ✔ — VF-26, émission (révoque le précédent), journal de configuration |
| `DELETE /api/v1/acces/scim/jeton` | E1 | 300 ms | à mesurer (fin de semaine) — VF-26, révocation, journal de configuration |
| `GET /api/v1/acces/groupes-provisionnes` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 921 éch.) : p95 87 ms ✔ — VF-26, paginé |
| `PUT /api/v1/acces/groupes-provisionnes/{id}/roles` | E1 | 500 ms | à mesurer (fin de semaine) — VF-26, recalcul synchrone des rôles des membres (≤ 10 000), journal de configuration |
| `GET /api/v1/acces/protection-administration` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 920 éch.) : p95 72 ms ✔ — VF-26 |
| `PUT /api/v1/acces/protection-administration` | E1 | 300 ms | à mesurer (fin de semaine) — VF-26, journal de configuration |
| `GET /scim/v2/Users` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 53707 éch.) : p95 18 ms ✘ (53409 assertions) — VF-26, filtre `eq`, `count` ≤ 100 |
| `POST /scim/v2/Users` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 53712 éch.) : p95 19 ms ✘ (53411 assertions) — VF-26, client SCIM du tenant (Entra) ; quota par tenant relevé pour le tir (`VINAFOOD_SCIM_PAR_TENANT`), sinon 429 |
| `GET /scim/v2/Users/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — VF-26 |
| `PATCH /scim/v2/Users/{id}` | E1 | 500 ms | à mesurer (fin de semaine) — VF-26, client SCIM du tenant (Entra) |
| `DELETE /scim/v2/Users/{id}` | E1 | 500 ms | à mesurer (fin de semaine) — VF-26, désactivation, jamais effacement |
| `GET /scim/v2/Groups` | L2 | 300 ms | à mesurer (fin de semaine) — VF-26, filtre `eq`, `count` ≤ 100 |
| `POST /scim/v2/Groups` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 1 éch.) : p95 84 ms ✔ — VF-26, membres ≤ 10 000, recalcul synchrone des rôles |
| `GET /scim/v2/Groups/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — VF-26 |
| `PATCH /scim/v2/Groups/{id}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 3337 éch.) : p95 16 ms ✘ (3337 assertions) — VF-26, membres ≤ 10 000 (tir au volume maximal : `perf/donnees/vf26-membres.csv`), au plus 100 opérations, recalcul synchrone des rôles |
| `DELETE /scim/v2/Groups/{id}` | E1 | 500 ms | à mesurer (fin de semaine) — VF-26, rôles retirés aux membres |
| `GET /scim/v2/ServiceProviderConfig` | L1 | 150 ms | à mesurer (fin de semaine) — VF-26, capacités annoncées au client SCIM |
| `GET /api/v1/licences/releves` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf32`, 29124 éch.) : p95 55 ms ✔ — VF-32, historique paginé (≤ 100) et filtré par jours, 365 relevés par tenant du jeu « volume » |
| `GET /api/v1/plateforme/locataires/{id}/licences/releves` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf32`, 9629 éch.) : p95 17 ms ✔ — VF-32, console : registre puis lecture dans la portée du tenant |
| `GET /api/v1/installations` | L2 | 300 ms | 1 util. : 18 ms ✔ · nominal : 41 ms ✔ |
| `POST /api/v1/installations` | E1 | 500 ms | 1 util. : 20 ms ✔ · nominal : 45 ms ✔ |
| `POST /api/v1/installations/{id}/fermeture` | E1 | 500 ms | 1 util. : 29 ms ✔ · nominal : 71 ms ✔ — termine désormais les affectations ouvertes du site (VF-01d), à remesurer |
| `GET /api/v1/installations/{id}` | L1 | 150 ms | à mesurer (plan `mt03`) — un site et sa version (`ETag`) (VF-01d) |
| `PUT /api/v1/installations/{id}` | E1 | 500 ms | à mesurer (plan `mt03`) — réglage d'un site sur la version lue (`If-Match`) (VF-01d) |
| `GET /api/v1/installations/{id}/lieux-stockage` | L2 | 300 ms | à mesurer (plan `mt03`) — lieux de stockage d'un site, ex-unités (VF-01a) |
| `POST /api/v1/installations/{id}/lieux-stockage` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf13`, 1 éch.) : p95 65 ms ✔ — ouverture d'un lieu typé (VF-01a) |
| `GET /api/v1/installations/types` | L2 | 300 ms | 1 util. : 17 ms ✔ · nominal : 58 ms ✔ |
| `GET /api/v1/installations/types-lieux` | L2 | 300 ms | à mesurer (plan `mt03`) — types de lieu de stockage du catalogue désigné (VF-01a) |
| `GET /api/v1/regions` | L2 | 300 ms | à mesurer (plan `mt03`) — régions du tenant, référentiel borné (VF-01a) |
| `POST /api/v1/regions` | E1 | 500 ms | à mesurer (plan `mt03`) — création d'une région (VF-01a) |
| `GET /api/v1/organisations-partenaires` | L1 | 150 ms | à mesurer (plan `mt03`) — organisations partenaires du tenant, référentiel borné (VF-01b) |
| `POST /api/v1/organisations-partenaires` | E1 | 500 ms | à mesurer (plan `mt03`) — inscription d'un partenaire, journal de configuration (VF-01b) |
| `GET /api/v1/organisations-partenaires/{partenaire}/affectations` | L1 | 150 ms | à mesurer (plan `mt03`) — affectations d'un partenaire (VF-01b) |
| `POST /api/v1/organisations-partenaires/{partenaire}/affectations` | E1 | 500 ms | à mesurer (plan `mt03`) — affectation d'un prestataire à un site, contrôle du chevauchement (VF-01b) |
| `POST /api/v1/organisations-partenaires/{partenaire}/affectations/{affectation}/fin` | E1 | 500 ms | à mesurer (plan `mt03`) — fin d'une affectation (VF-01b) |
| `GET /api/v1/installations/parametres` | L2 | 300 ms | 1 util. : 26 ms ✔ · nominal : 76 ms ✔ |
| `POST /api/v1/installations/parametres` | E1 | 500 ms | 1 util. : 24 ms ✔ · nominal : 81 ms ✔ |
| `GET /api/v1/prevision/contingents` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf07`, 2684 éch.) : p95 77 ms ✔ — contingents du tenant et leurs cédules, référentiel borné à 200 contingents (VF-07a) |
| `POST /api/v1/prevision/contingents` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf07`, 1 éch.) : p95 74 ms ✔ — création d'un contingent (VF-07a) |
| `POST /api/v1/prevision/contingents/{id}/cedules` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf07`, 1 éch.) : p95 59 ms ✔ — cédule d'un contingent sur un site de la portée (VF-07a) |
| `GET /api/v1/prevision/previsions` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 128 éch.) : p95 189 ms ✔ · charge 100 util. (`vf34-charge`, 253 éch.) : p95 151 ms ✔ · 10 util. (`vf16`, 5181 éch.) : p95 111 ms ✔ — prévision expliquée de 1 à 31 jours × types de repas : cédules, historique de la fenêtre, facteurs (VF-16) |
| `PUT /api/v1/prevision/presences-reelles` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf16`, 455 éch.) : p95 95 ms ✔ — présence réelle d'un repas, corrigée sur place (VF-16) |
| `GET /api/v1/prevision/facteurs` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf16`, 5179 éch.) : p95 67 ms ✔ — facteurs d'un site qui chevauchent la période, bornés à 1 000 (VF-16) |
| `POST /api/v1/prevision/facteurs` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf16`, 455 éch.) : p95 87 ms ✔ — déclaration d'un facteur de travaux ou d'événement (VF-16) |
| `DELETE /api/v1/prevision/facteurs/{id}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf16`, 455 éch.) : p95 73 ms ✔ — retrait d'un facteur (VF-16) |
| `GET /api/v1/prevision/parametres` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf16`, 5629 éch.) : p95 60 ms ✔ — paramètres de prévision et `ETag` (VF-16) |
| `PUT /api/v1/prevision/parametres` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf16`, 454 éch.) : p95 94 ms ✔ — stratégie et réglages sous `If-Match`, journal de configuration (VF-16) |
| `GET /api/v1/prevision/types` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf16`, 5176 éch.) : p95 94 ms ✔ — types de repas, de travaux et d'événements désignés (VF-16) |
| `GET /api/v1/prevision/popularites` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf17`, 2350 éch.) : p95 100 ms ✔ — popularité relative des plats d'un repas, expliquée : portions servies de la fenêtre (≤ 25 000 lignes), types des mets (≤ 1 000), configurations (≤ 20) (VF-17) |
| `GET /api/v1/prevision/popularite/parametres` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf17`, 3496 éch.) : p95 58 ms ✔ — paramètres de la popularité et `ETag` (VF-17) |
| `PUT /api/v1/prevision/popularite/parametres` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf17`, 1146 éch.) : p95 92 ms ✔ — stratégie, fenêtre, saison et minimum sous `If-Match`, journal de configuration (VF-17) |
| `GET /api/v1/prevision/quantites` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf18`, 9333 éch.) : p95 113 ms ✔ — quantités recommandées des mets d'un repas, expliquées : prévision des présences du jour, popularité (VF-17), portions servies et présences réelles de la fenêtre (≤ 365 jours), surplus utilisables (≤ 100 mets), mets du menu et demandés (≤ 30) (VF-18) |
| `GET /api/v1/prevision/quantites/parametres` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf18`, 10636 éch.) : p95 48 ms ✔ — paramètres des quantités et `ETag` (VF-18) |
| `PUT /api/v1/prevision/quantites/parametres` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf18`, 1308 éch.) : p95 75 ms ✔ — stratégie, fenêtre, minimum et déduction des surplus sous `If-Match`, journal de configuration (VF-18) |
| `GET /api/v1/menu/journees-thematiques` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf07`, 2684 éch.) : p95 78 ms ✔ — valeurs du catalogue désigné pour le rôle `menu.journees-thematiques` (VF-07b) |
| `GET /api/v1/menu/calage` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf07`, 2681 éch.) : p95 85 ms ✔ — durée proposée et expliquée : cédules en vigueur du site lues par le port publié de `prevision` (VF-07b) |
| `GET /api/v1/menu/cycles` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 132 éch.) : p95 117 ms ✔ · charge 100 util. (`vf34-charge`, 258 éch.) : p95 97 ms ✔ · 10 util. (`vf07`, 2681 éch.) : p95 72 ms ✔ — cycles paginés, filtrés par site et par portée (VF-07b) |
| `POST /api/v1/menu/cycles` | E1 | 500 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 127 éch.) : p95 168 ms ✔ · charge 100 util. (`vf34-charge`, 250 éch.) : p95 122 ms ✔ · 10 util. (`vf07`, 560 éch.) : p95 96 ms ✔ · 10 util. (`vf08-menus`, 173 éch.) : p95 115 ms ✔ — création d'un cycle calé sur les cédules du site (VF-07b) |
| `GET /api/v1/menu/cycles/{id}` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf07`, 2679 éch.) : p95 180 ms ✘ (p95 > 150 ms) · 10 util. (`vf08-menus`, 173 éch.) : p95 94 ms ✔ — cycle et ses journées d'exception (VF-07b) |
| `PUT /api/v1/menu/cycles/{id}/exceptions/{jour}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf07`, 560 éch.) : p95 110 ms ✔ — journée d'exception prévue ou remplacée (VF-07b) |
| `DELETE /api/v1/menu/cycles/{id}/exceptions/{jour}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf07`, 559 éch.) : p95 99 ms ✔ — journée d'exception retirée (VF-07b) |
| `GET /api/v1/menu/cycles/{id}/calendrier` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 132 éch.) : p95 148 ms ✔ · charge 100 util. (`vf34-charge`, 257 éch.) : p95 113 ms ✔ · 10 util. (`vf07`, 2677 éch.) : p95 94 ms ✔ — calendrier de 1 à 62 jours : jour du cycle, journée d'exception, contingents présents (VF-07b) |
| `PUT /api/v1/menu/cycles/{id}/repas` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 173 éch.) : p95 158 ms ✔ — choix d'un repas sous `If-Match`, modification tracée (VF-08) |
| `POST /api/v1/menu/cycles/{id}/soumission` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 345 éch.) : p95 229 ms ✔ — soumission contrôlée par les règles actives, verrou optimiste (VF-08) |
| `POST /api/v1/menu/cycles/{id}/approbation` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 172 éch.) : p95 93 ms ✔ — approbation par la gestion de contrats (VF-08) |
| `POST /api/v1/menu/cycles/{id}/retour` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 172 éch.) : p95 89 ms ✔ — retour avec commentaire (VF-08) |
| `GET /api/v1/menu/cycles/{id}/modifications` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 1042 éch.) : p95 99 ms ✔ — historique paginé des modifications du menu (VF-08) |
| `GET /api/v1/menu/cycles/{id}/controles` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 128 éch.) : p95 710 ms ✔ · charge 100 util. (`vf34-charge`, 255 éch.) : p95 544 ms ✔ · 10 util. (`vf08-menus`, 1049 éch.) : p95 522 ms ✔ — règles actives évaluées à la lecture sur tout le cycle, coûts des mets compris (VF-08) |
| `GET /api/v1/inventaire/valeurs` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf11-inventaire`, 1609 éch.) : p95 91 ms ✔ — valeur du stock par site lisible, sommée sur le journal (VF-11, EF-31) |
| `GET /api/v1/inventaire/sites/{siteId}` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 136 éch.) : p95 189 ms ✔ · charge 100 util. (`vf34-charge`, 263 éch.) : p95 145 ms ✔ · 10 util. (`vf11-inventaire`, 1603 éch.) : p95 137 ms ✔ — synthèse : valeur, denrées négatives ou hors seuil, dernière prise et prise en cours (VF-11) |
| `GET /api/v1/inventaire/sites/{siteId}/denrees` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 194 éch.) : p95 603 ms ✔ · charge 100 util. (`vf34-charge`, 386 éch.) : p95 450 ms ✔ · 10 util. (`vf11-inventaire`, 1602 éch.) : p95 385 ms ✔ — inventaire théorique et valeur par denrée, paginé (VF-11, EF-33) |
| `GET /api/v1/inventaire/sites/{siteId}/mouvements` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf11-inventaire`, 1600 éch.) : p95 120 ms ✔ — journal paginé, filtré par denrée et par jours (VF-11, EF-33) |
| `GET /api/v1/inventaire/sites/{siteId}/bilan` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf11-inventaire`, 1600 éch.) : p95 109 ms ✔ — entrées, utilisations et corrections d'au plus 366 jours (VF-11, EF-35) |
| `GET /api/v1/inventaire/references` | L2 | 300 ms | à mesurer — motifs d'ajustement, périodicités et unités désignés du tenant, en vigueur (VF-11, EF-32) |
| `GET /api/v1/inventaire/parametres` | L2 | 300 ms | à mesurer — seuil d'écart, comptage à l'aveugle et délai d'échéance des lots du tenant, avec sa version (VF-11, VF-12, EF-32, EF-34, EF-63) |
| `PUT /api/v1/inventaire/parametres` | E1 | 500 ms | à mesurer — remplacement des paramètres à la version lue (`If-Match`), journal de configuration (VF-11, EF-32, EF-63) |
| `GET /api/v1/inventaire/sites/{siteId}/prises` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf11-inventaire`, 1600 éch.) : p95 81 ms ✔ — prises du site paginées, de la plus récente (VF-11, EF-32) |
| `GET /api/v1/inventaire/prises/{priseId}` | L2 | 300 ms | à mesurer — une prise : état, lignes comptées, à confirmer et écart valorisé (VF-11, EF-32) |
| `GET /api/v1/inventaire/prises/{priseId}/lignes` | L3 | 1 s | à mesurer — articles de la prise paginés par nom, théorique révélé selon le comptage à l'aveugle (VF-11, EF-32) |
| `POST /api/v1/inventaire/sites/{siteId}/ajustements` | E1 | 500 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 135 éch.) : p95 239 ms ✔ · charge 100 util. (`vf34-charge`, 261 éch.) : p95 163 ms ✔ · 10 util. (`vf11-inventaire`, 1859 éch.) : p95 171 ms ✔ — ajustement motivé (VF-11, EF-32) |
| `POST /api/v1/inventaire/sites/{siteId}/prises` | T1 | 2 s | à mesurer — prise commencée sur toutes les denrées du site (une ligne par position) (VF-11, EF-32) |
| `PUT /api/v1/inventaire/prises/{priseId}/lignes/{denreeId}` | E1 | 500 ms | à mesurer — compte d'une denrée, écart au théorique contrôlé (VF-11, EF-32, EF-63) |
| `POST /api/v1/inventaire/prises/{priseId}/terminer` | T1 | 2 s | à mesurer — terminaison : écarts figés et ajustements écrits sous verrou du site (VF-11, EF-32) |
| `GET /api/v1/inventaire/sites/{siteId}/lots` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 190 éch.) : p95 168 ms ✔ · charge 100 util. (`vf34-charge`, 384 éch.) : p95 151 ms ✔ · 10 util. (`vf12-lots-congelation`, 4801 éch.) : p95 201 ms ✔ — lots du site restants, du premier périmé, filtrés par denrée ou à l'échéance du délai du tenant (VF-12, EF-34) |
| `POST /api/v1/inventaire/sites/{siteId}/lots` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf12-lots-congelation`, 789 éch.) : p95 150 ms ✔ — inscription d'un lot sur du stock hors lot, sous verrou du site (VF-12, EF-34) |
| `GET /api/v1/inventaire/sites/{siteId}/congelations` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf12-lots-congelation`, 2398 éch.) : p95 209 ms ✔ — registre de congélation paginé, date limite d'utilisation calculée, du plus urgent (VF-12, EF-44) |
| `GET /api/v1/inventaire/sites/{siteId}/references-congelation` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf12-lots-congelation`, 3184 éch.) : p95 93 ms ✔ — lieux de stockage, durées de conservation du tenant et surplus congelables (≤ 100) (VF-12, EF-44) |
| `POST /api/v1/inventaire/sites/{siteId}/congelations` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf12-lots-congelation`, 788 éch.) : p95 177 ms ✔ — congélation d'une denrée (lot enfant) ou d'un surplus, sous verrou du site (VF-12, EF-44) |
| `POST /api/v1/inventaire/congelations/{congelationId}/retraits` | E1 | 500 ms | à mesurer — retrait d'un surplus congelé, en ajout seul (VF-12, EF-44) |
| `GET /api/v1/finance/references` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf23`, 1990 éch.) : p95 193 ms ✔ — types de charges internes et unités désignés, sites du tenant avec lecture et émission permises, seuil d'approbation (VF-23, EF-54) |
| `GET /api/v1/finance/denrees` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf23`, 1990 éch.) : p95 161 ms ✔ — au plus 20 denrées actives sur un texte de 2 à 100 caractères (VF-23, EF-54) |
| `GET /api/v1/finance/mets` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf23`, 1987 éch.) : p95 206 ms ✔ — mets actifs du bottin, paginés, pour la production centralisée (VF-23, EF-54) |
| `GET /api/v1/finance/transferts` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf23`, 3967 éch.) : p95 179 ms ✔ — transferts envoyés, reçus ou à approuver d'un site de la portée, paginés (VF-23, EF-54) |
| `GET /api/v1/finance/transferts/{id}` | L2 | 300 ms | à mesurer (plan `vf23`) — un transfert : lignes valorisées, actes, charge interne et version (`ETag`) (VF-23, EF-54) |
| `POST /api/v1/finance/transferts` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf23`, 588 éch.) : p95 374 ms ✔ — envoi de 1 à 100 lignes, numéro réservé, expédition au coût moyen pondéré ou au coût de revient (VF-23, EF-54) |
| `POST /api/v1/finance/transferts/{id}/approbation` | E1 | 500 ms | à mesurer (plan `vf23`) — approbation à la version lue (`If-Match`) puis expédition sous le verrou du site émetteur (VF-23, EF-54) |
| `POST /api/v1/finance/transferts/{id}/refus` | E1 | 500 ms | à mesurer (plan `vf23`) — refus motivé à la version lue (`If-Match`) (VF-23, EF-54) |
| `POST /api/v1/finance/transferts/{id}/reception` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf23`, 586 éch.) : p95 245 ms ✔ — réception, entrée au coût d'expédition et charge interne (VF-23, EF-54) |
| `POST /api/v1/finance/transferts/{id}/annulation` | E1 | 500 ms | à mesurer (plan `vf58`) — annulation motivée d'un transfert en transit à la version lue (`If-Match`) : retour des quantités et des lots à l'émetteur sous le verrou de son site, sans charge interne (VF-58, EF-54) |
| `GET /api/v1/finance/lots-transferables` | L1 | 150 ms | à mesurer (plan `vf58`) — lots en stock d'une denrée au site émetteur, premier périmé d'abord, au plus 100 (VF-58, EF-54) |
| `GET /api/v1/finance/parametres` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf23`, 1980 éch.) : p95 143 ms ✔ — seuil d'approbation des transferts et devise de tenue du tenant, avec leur version (VF-23, VF-44, EF-54, EF-51) |
| `PUT /api/v1/finance/parametres` | E1 | 500 ms | à mesurer — remplacement du seuil à la version lue (`If-Match`), journal de configuration (VF-23, EF-54) |
| `GET /api/v1/finance/controle-prix/references` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf21`, 4709 éch.) : p95 79 ms ✔ — périmètre, fournisseurs et sites filtrables, semaine ISO courante et tolérances (VF-21, EF-43) |
| `GET /api/v1/finance/controle-prix` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 73 éch.) : p95 127 ms ✔ · charge 100 util. (`vf34-charge`, 143 éch.) : p95 93 ms ✔ · 10 util. (`vf21`, 9415 éch.) : p95 72 ms ✔ — contrôle d'une semaine ISO calculé à la lecture, ≤ 300 factures : réceptions en une lecture, prix une lecture par facture, lignes paginées (VF-21, EF-43) |
| `GET /api/v1/finance/controle-prix/export.csv` | Export | 5 s | à mesurer (plan `vf41`) — contrôle entier de la semaine filtrée en CSV, même borne que l'écran (≤ 300 factures), en-têtes dans la langue demandée (VF-41, EF-43) |
| `GET /api/v1/finance/controle-prix/commandes/{numero}` | L2 | 300 ms | à mesurer (plan `vf21`) — commande envoyée à facturer, réception et articles (VF-21, EF-43) |
| `GET /api/v1/finance/controle-prix/parametres` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf21`, 4703 éch.) : p95 64 ms ✔ — tolérances d'écart et seuil de double contrôle, avec leur version (VF-21, EF-43) |
| `PUT /api/v1/finance/controle-prix/parametres` | E1 | 500 ms | à mesurer — remplacement des tolérances à la version lue (`If-Match`), journal de configuration (VF-21, EF-43) |
| `POST /api/v1/finance/factures` | E1 | 500 ms | à mesurer — saisie d'une facture de 1 à 100 lignes rattachée à une commande envoyée (VF-21, EF-43) |
| `GET /api/v1/finance/demandes` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf21`, 4704 éch.) : p95 67 ms ✔ — demandes de crédit et de charge de la portée, paginées (VF-21, EF-43) |
| `GET /api/v1/finance/demandes/{id}` | L2 | 300 ms | à mesurer (plan `vf21`) — une demande : lignes et facteurs figés, actes et version (`ETag`) (VF-21, EF-43) |
| `POST /api/v1/finance/demandes` | E1 | 500 ms | à mesurer — préparation d'un brouillon : contrôle de la facture recalculé, numéro réservé (VF-21, EF-43) |
| `POST /api/v1/finance/demandes/{id}/emission` | E1 | 500 ms | à mesurer — émission à la version lue (`If-Match`), double contrôle au-delà du seuil, événement publié (VF-21, EF-43) |
| `POST /api/v1/finance/demandes/{id}/reponse` | E1 | 500 ms | à mesurer — réponse du fournisseur consignée à la version lue (`If-Match`) (VF-21, EF-43) |
| `POST /api/v1/finance/demandes/{id}/reglement` | E1 | 500 ms | à mesurer — règlement constaté à la version lue (`If-Match`) (VF-21, EF-43) |
| `POST /api/v1/finance/demandes/{id}/pieces-jointes` | E1 | 500 ms | à mesurer (plan `vf41`) — dépôt d'une pièce de 5 Mio au plus : format et contenu jugés par les octets, binaire au stockage puis inscription (VF-41, EF-43) |
| `GET /api/v1/finance/demandes/{id}/pieces-jointes` | L1 | 150 ms | à mesurer (plan `vf41`) — au plus cinq pièces d'une demande de la portée (VF-41, EF-43) |
| `GET /api/v1/finance/demandes/{id}/pieces-jointes/{pieceId}` | L2 | 300 ms | à mesurer (plan `vf41`) — binaire d'une pièce de 5 Mio au plus, en pièce attachée (VF-41, EF-43) |
| `GET /api/v1/finance/budgets/references` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf22`, 1193 éch.) : p95 177 ms ✔ — calendrier, sites de la portée et leur prestataire au jour, fréquences, seuils d'alerte, dernière écriture (VF-22, EF-51) · variante prestataire rattaché (VF-75, ADR 0195) : lui seul comme prestataire, sur ses sites — à mesurer en fin de série (plan `vf22`) |
| `GET /api/v1/finance/budgets/consommation` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 73 éch.) : p95 155 ms ✔ · charge 100 util. (`vf34-charge`, 143 éch.) : p95 166 ms ✔ · 10 util. (`vf22`, 2385 éch.) : p95 192 ms ✔ — consommation d'un exercice calculée à la lecture : un budget et des cumuls par site, cumuls par jour pour les périodes (VF-22, EF-51, EF-52) · variante prestataire rattaché (VF-75, ADR 0195) : ses budgets et les écritures que leurs périodes couvrent (attribution en mémoire, aucune requête de plus) — à mesurer en fin de série (plan `vf22`) |
| `GET /api/v1/finance/budgets/previsionnel` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 73 éch.) : p95 548 ms ✔ · charge 100 util. (`vf34-charge`, 143 éch.) : p95 556 ms ✔ · 10 util. (`vf22`, 1191 éch.) : p95 635 ms ✔ — six semaines, au plus 20 sites : présences, menus approuvés et coûts publiés lus par ports, journal par jour (VF-22, EF-53) · variante prestataire rattaché (VF-75, ADR 0195) : réalisé des jours de ses budgets (périodes lues en plus) et ses seules saisies (`prestataire_id`) — à mesurer en fin de série (plan `vf22`) |
| `PUT /api/v1/finance/budgets/previsionnel/{siteId}/{semaine}` | E1 | 500 ms | à mesurer — prévisionnel hebdomadaire saisi par le prestataire, en ajout seul (VF-22, EF-53) · variante prestataire rattaché (VF-75, ADR 0195) : lecture de ses affectations pour borner la semaine, saisie attribuée à son prestataire — à mesurer en fin de série (plan `vf22`) |
| `GET /api/v1/finance/budgets` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf22`, 1188 éch.) : p95 142 ms ✔ — budgets de la portée, paginés (VF-22, EF-51) · variante prestataire rattaché (VF-75, ADR 0195) : une condition de plus sur le prestataire du budget — à mesurer en fin de série (plan `vf22`) |
| `GET /api/v1/finance/budgets/{id}` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf22`, 1185 éch.) : p95 144 ms ✔ — un budget : montants courants et approuvés, révisions, version (`ETag`) (VF-22, EF-51) · variante prestataire rattaché (VF-75, ADR 0195) : budget d'un autre prestataire introuvable, sans requête de plus — à mesurer en fin de série (plan `vf22`) |
| `POST /api/v1/finance/budgets` | E1 | 500 ms | à mesurer — saisie d'un budget annuel en douze montants, révision 1 en brouillon (VF-22, EF-51) |
| `PUT /api/v1/finance/budgets/{id}` | E1 | 500 ms | à mesurer — nouvelle révision en brouillon à la version lue (`If-Match`) (VF-22, EF-51) |
| `POST /api/v1/finance/budgets/{id}/approbation` | E1 | 500 ms | à mesurer — approbation par une autre personne que l'auteur, à la version lue (`If-Match`) (VF-22, EF-51) |
| `GET /api/v1/finance/budgets/imputations` | L2 | 300 ms | à mesurer (plan `vf41`) — file de reprise des imputations budgétaires, filtrée par état, paginée (VF-41, EF-51) |
| `POST /api/v1/finance/budgets/imputations/{id}/relance` | E1 | 500 ms | à mesurer (plan `vf41`) — remise en attente d'une imputation abandonnée (VF-41, EF-51) |
| `GET /api/v1/finance/taux-change` | L2 | 300 ms | à mesurer (plan `vf44`) — taux de change du tenant, filtrés par devise, paginés (VF-44, EF-51) |
| `POST /api/v1/finance/taux-change` | E1 | 500 ms | à mesurer (plan `vf44`) — ajout d'un taux daté vers la devise de tenue, journal de configuration (VF-44, EF-51) |
| `GET /api/v1/finance/budgets/ecritures` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf22`, 1184 éch.) : p95 140 ms ✔ — journal immuable des écritures d'un exercice, paginé (VF-22, EF-51) · variante prestataire rattaché (VF-75, ADR 0195) : `exists` corrélé sur les périodes de ses budgets du site, dans la même requête paginée — à mesurer en fin de série (plan `vf22`) |
| `GET /api/v1/finance/budgets/comptes-a-payer` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf22`, 1184 éch.) : p95 131 ms ✔ — factures de l'exercice, débours et solde, paginées (VF-22, EF-51) · variante prestataire rattaché (VF-75, ADR 0195) : `exists` corrélé sur les périodes de ses budgets du site, dans la même requête paginée — à mesurer en fin de série (plan `vf22`) |
| `POST /api/v1/finance/budgets/comptes-a-payer/{factureId}/debours` | E1 | 500 ms | à mesurer (attente du verrou consultatif de la facture comprise) — débours borné au solde (VF-22, EF-51) |
| `PUT /api/v1/finance/budgets/parametres` | E1 | 500 ms | à mesurer — seuils d'alerte à la version lue (`If-Match`), journal de configuration (VF-22, EF-52) |
| `GET /api/v1/menu/cycles/{id}/cout-previsionnel` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 128 éch.) : p95 520 ms ✔ · charge 100 util. (`vf34-charge`, 255 éch.) : p95 385 ms ✔ · 10 util. (`vf08-menus`, 1044 éch.) : p95 405 ms ✔ — coût par convive du cycle, de chaque jour et de chaque repas, calculé à la lecture (VF-08) |
| `GET /api/v1/menu/cycles/{id}/popularites` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf17`, 2348 éch.) : p95 482 ms ✔ — popularité prévue des mets de chaque repas composé du cycle (≤ 500 repas), lue par le port publié de `prevision` (VF-17) |
| `GET /api/v1/menu/cycles/{id}/recommandations` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf19`, 1374 éch.) : p95 1526 ms ✘ (p95 > 1000 ms, p99 > 2000 ms) — propositions expliquées d'une stratégie sur 1 à 28 jours : mets du bottin (≤ 500, 20 candidats par type), surplus (≤ 100), historique servi (≤ 393 jours), admission par les règles bloquantes (VF-19, EF-26, EF-48, EF-49) |
| `POST /api/v1/menu/cycles/{id}/recommandations/decisions` | E1 | 500 ms | à mesurer (hors plan `vf19` : une proposition décidée n'est plus proposée, une décision par proposition) — propositions recalculées, composition du cycle sous `If-Match`, décision en ajout seul (VF-19) |
| `GET /api/v1/menu/cycles/{id}/recommandations/decisions` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf19`, 452 éch.) : p95 143 ms ✔ — décisions du cycle paginées, les plus récentes d'abord (VF-19) |
| `POST /api/v1/menu/cycles/{id}/simulations/calcul` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf20`, 1422 éch.) : p95 366 ms ✔ — simulation sans écriture sur 1 à 28 jours : chiffrage des mets (≤ 500), présences prévues (≤ 31 jours), stock théorique (≤ 6 000 denrées), production observée sur 56 jours (≤ 20 000 faits), calcul pur par attribution séquentielle de ≤ 10 variations (VF-20, EF-28) |
| `POST /api/v1/menu/cycles/{id}/simulations` | E1 | 1 s | à mesurer (plan `vf20`) — simulation préalable puis scénario en ajout seul (≤ 50 par cycle) (VF-20) |
| `GET /api/v1/menu/cycles/{id}/simulations` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf20`, 1420 éch.) : p95 103 ms ✔ — scénarios du cycle paginés, les plus récents d'abord (VF-20) |
| `GET /api/v1/menu/cycles/{id}/simulations/{scenarioId}` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf20`, 1420 éch.) : p95 349 ms ✘ (1420 assertions) — scénario enregistré recalculé sur les données du moment (VF-20) |
| `GET /api/v1/menu/cycles/{id}/simulations/comparaison` | L3 | 2 s | VF-34, 6 déc. 2026 : 10 util. (`vf20`, 1416 éch.) : p95 353 ms ✘ (1416 assertions) — 2 ou 3 scénarios recalculés côte à côte (VF-20) |
| `POST /api/v1/menu/cycles/{id}/simulations/{scenarioId}/application` | E1 | 500 ms | à mesurer (hors plan `vf20` : un scénario appliqué ne change plus rien) — remplacements composés au cycle sous `If-Match`, admission par les règles (VF-20) |
| `GET /api/v1/menu/reemplois` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf19`, 452 éch.) : p95 136 ms ✔ — réemploi proposé, accepté, refusé ou « congeler avant » de chaque surplus du site au jour : cycle courant (≤ 20 examinés), stratégie de réemploi (VF-19, EF-48) |
| `GET /api/v1/menu/menu-du-jour` | L3 | 1 s | à mesurer (plan `vf42`) — sites consultables de la portée, cycle approuvé du site au jour (≤ 3 lus), mets et allergènes publiés (≤ 500 recettes), sans écriture (VF-42) |
| `GET /api/v1/menu/mets` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 1431 éch.) : p95 127 ms ✔ — mets actifs du bottin et leurs familles, paginés (VF-08) |
| `PUT /api/v1/menu/mets/{recetteId}/familles` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 390 éch.) : p95 154 ms ✔ — familles d'un mets sous `If-Match`, journal de configuration (VF-08) |
| `GET /api/v1/menu/references` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 1040 éch.) : p95 118 ms ✔ — types de repas, familles et types de plat du tenant (VF-08) |
| `GET /api/v1/menu/strategies` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 1039 éch.) : p95 70 ms ✔ — stratégies de composition offertes (VF-08) |
| `GET /api/v1/menu/regles` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 1039 éch.) : p95 79 ms ✔ — règles du tenant, au plus 30 (VF-08) |
| `POST /api/v1/menu/regles` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 1 éch.) : p95 69 ms ✔ — règle créée sous verrou du plafond, journal de configuration (VF-08) |
| `PUT /api/v1/menu/regles/{id}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf08-menus`, 391 éch.) : p95 157 ms ✔ — règle modifiée sous `If-Match`, journal de configuration (VF-08) |
| `GET /api/v1/production/references` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 198 éch.) : p95 218 ms ✔ · charge 100 util. (`vf34-charge`, 396 éch.) : p95 146 ms ✔ · 10 util. (`vf13`, 3065 éch.) : p95 111 ms ✔ — types de repas, catégories et causes de pertes, unités désignés, lieux de stockage du site (VF-13) |
| `GET /api/v1/production/mets` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf13`, 3058 éch.) : p95 93 ms ✔ — mets actifs du bottin, paginés (VF-13) |
| `GET /api/v1/production/denrees` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf13`, 3056 éch.) : p95 66 ms ✔ — au plus 20 denrées actives sur un texte de 2 à 100 caractères (VF-13) |
| `GET /api/v1/production/journee` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 199 éch.) : p95 122 ms ✔ · charge 100 util. (`vf34-charge`, 400 éch.) : p95 108 ms ✔ · 10 util. (`vf13`, 3061 éch.) : p95 70 ms ✔ — productions d'un site un jour (≤ 1 000) et seuil d'écart du tenant (VF-13) |
| `PUT /api/v1/production/productions` | E1 | 500 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 197 éch.) : p95 242 ms ✔ · charge 100 util. (`vf34-charge`, 392 éch.) : p95 175 ms ✔ · 10 util. (`vf13`, 401 éch.) : p95 103 ms ✔ — 1 à 30 mets d'un repas, écriture native unique par mets (`ON CONFLICT`), `ProductionEnregistree` publié (VF-13) |
| `GET /api/v1/production/surplus` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf13`, 3060 éch.) : p95 65 ms ✔ — surplus encore utilisables, paginés, par `surplus_site_ix` (VF-13) |
| `POST /api/v1/production/surplus` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf13`, 401 éch.) : p95 123 ms ✔ — surplus rattaché à la production du repas, `SurplusDisponible` publié (VF-13) |
| `GET /api/v1/production/pertes` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 195 éch.) : p95 136 ms ✔ · charge 100 util. (`vf34-charge`, 390 éch.) : p95 99 ms ✔ · 10 util. (`vf13`, 3060 éch.) : p95 69 ms ✔ — pertes en vigueur d'au plus 31 jours, paginées, par `perte_site_ix` (VF-13) |
| `POST /api/v1/production/pertes` | E1 | 500 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 195 éch.) : p95 328 ms ✔ · charge 100 util. (`vf34-charge`, 387 éch.) : p95 276 ms ✔ · 10 util. (`vf13`, 401 éch.) : p95 202 ms ✔ — perte classée, contrôle EF-63 et valeur au coût de revient (lecture du coût du mets) (VF-13) |
| `POST /api/v1/production/pertes/{id}/corrections` | E1 | 500 ms | à mesurer (fin de semaine) — correction motivée en ajout seul, unicité par perte corrigée (VF-13) |
| `GET /api/v1/production/parametres` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf13`, 3054 éch.) : p95 58 ms ✔ — seuil d'écart et durée de conservation, `ETag` (VF-13) |
| `PUT /api/v1/production/parametres` | E1 | 500 ms | à mesurer (fin de semaine) — réglages sous `If-Match`, journal de configuration (VF-13) |
| `GET /api/v1/traiteur/references` | L1 | 150 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 231 éch.) : p95 151 ms ✘ (p95 > 150 ms) · charge 100 util. (`vf34-charge`, 462 éch.) : p95 126 ms ✔ · 10 util. (`vf30`, 3083 éch.) : p95 75 ms ✔ — types de service et unités désignés, sites ouverts de la portée, délai minimal du tenant (VF-30) |
| `POST /api/v1/traiteur/demandes` | E1 | 500 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 229 éch.) : p95 160 ms ✔ · charge 100 util. (`vf34-charge`, 455 éch.) : p95 133 ms ✔ · 10 util. (`vf30`, 195 éch.) : p95 79 ms ✔ — demande du résident : site et type vérifiés, délai minimal dans le fuseau du site, insertion de la demande et de sa première étape (VF-30) |
| `GET /api/v1/traiteur/mes-demandes` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 233 éch.) : p95 124 ms ✔ · charge 100 util. (`vf34-charge`, 465 éch.) : p95 104 ms ✔ · 10 util. (`vf30`, 3076 éch.) : p95 62 ms ✔ — demandes de la personne, paginées, par `demande_demandeur_ix` (VF-30) |
| `PUT /api/v1/traiteur/demandes/{id}` | E1 | 500 ms | à mesurer (fin de semaine) — modification par le résident sous verrou optimiste, une étape ajoutée (VF-30) |
| `POST /api/v1/traiteur/demandes/{id}/annulation` | E1 | 500 ms | à mesurer (fin de semaine) — annulation par le résident sous verrou optimiste (VF-30) |
| `DELETE /api/v1/traiteur/demandes/{id}/avis-courriel` | E1 | 500 ms | à mesurer (fin de semaine) — retrait par le résident de son adresse d'avis (VF-43) |
| `GET /api/v1/traiteur/demandes` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf30`, 3080 éch.) : p95 180 ms ✔ — demandes d'un site de la portée dans les états retenus, paginées, par `demande_site_ix` (VF-30) |
| `GET /api/v1/traiteur/demandes/{id}` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 228 éch.) : p95 121 ms ✔ · charge 100 util. (`vf34-charge`, 454 éch.) : p95 94 ms ✔ · 10 util. (`vf30`, 195 éch.) : p95 63 ms ✔ — détail : au plus 30 articles proposés et 50 étapes, coût masqué sans `cout.lire` (VF-30) |
| `POST /api/v1/traiteur/demandes/{id}/decisions` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf30`, 195 éch.) : p95 150 ms ✔ — décision du chef ; à l'acceptation, proposition (≤ 30 articles) et coût estimé par une seule lecture des coûts publiés (VF-30) |
| `POST /api/v1/traiteur/demandes/{id}/service` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf30`, 194 éch.) : p95 412 ms ✔ — service déclaré ; `DemandeTraiteurServie` consigné par l'inventaire dans la même transaction (≤ 30 articles, ingrédients des mets à l'échelle) (VF-30) ; VF-48 y ajoute une somme des sorties (≤ 30 origines) et l'inscription du coût, l'imputation budgétaire étant faite après validation : à remesurer |
| `POST /api/v1/traiteur/estimations` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf30`, 195 éch.) : p95 128 ms ✔ — coût estimé d'une proposition de 1 à 30 articles, sans écriture (VF-30) |
| `GET /api/v1/traiteur/mets` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf30`, 3077 éch.) : p95 83 ms ✔ — mets actifs du bottin, paginés (VF-30) |
| `GET /api/v1/traiteur/denrees` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf30`, 3074 éch.) : p95 58 ms ✔ — au plus 20 denrées actives sur un texte de 2 à 100 caractères (VF-30) |
| `GET /api/v1/traiteur/parametres` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf30`, 3072 éch.) : p95 53 ms ✔ — délai minimal du tenant, `ETag` (VF-30) |
| `PUT /api/v1/traiteur/parametres` | E1 | 500 ms | à mesurer (fin de semaine) — délai minimal sous `If-Match` (VF-30) |
| `GET /api/v1/traiteur/parametres/imputation` | L1 | 150 ms | à mesurer (fin de semaine, plan `vf48`) — catégorie d'imputation et au plus 50 forfaits par type, `ETag` (VF-48) |
| `PUT /api/v1/traiteur/parametres/imputation` | E1 | 500 ms | à mesurer (fin de semaine) — catégorie et forfaits sous `If-Match`, forfaits effacés puis réinscrits (VF-48) |
| `GET /api/v1/pilotage/references` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf24`, 97 éch.) : p95 105 ms ✔ — sites lisibles (`pilotage.lire` et `cout.lire`, ≤ 200), organisation entière, rapports, périodicités et axes (VF-24) ; axes admis par rapport (VF-51) |
| `GET /api/v1/pilotage/rapports/couts` | T1 | 2 s | VF-34b, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 32 éch.) : p95 1303 ms ✔ · VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 73 éch.) : p95 5031 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) · charge 100 util. (`vf34-charge`, 145 éch.) : p95 5420 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) · 10 util. (`vf24`, 372 éch.) : p95 5153 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) — rapport calculé à la lecture : ≤ 20 000 agrégats par période, coûts lus par lots de 500 recettes (3 couples version/prix par site), consolidation et page des lignes (VF-24, ADR 0128) ; VF-51 : achats reçus (≤ 20 000 agrégats site × fournisseur × denrée), valeur d'inventaire en fin de période (≤ 200 sites), coût par convive (consommations et présences de tous les sites en deux lectures, ≤ 365 jours) — plan `vf51` écrit, non mesuré |
| `GET /api/v1/pilotage/rapports/couts/evolution` | T1 | 2 s | VF-34, 6 déc. 2026 : 10 util. (`vf24`, 90 éch.) : p95 2493 ms ✘ (p95 > 2000 ms) — 2 à 12 périodes (6 par défaut), un calcul borné par période (VF-24) ; VF-51 : mêmes bornes pour les rapports comptables (plan `vf51`, non mesuré) |
| `GET /api/v1/pilotage/rapports/couts/export.csv` | T1 | 2 s | VF-34, 6 déc. 2026 : 10 util. (`vf24`, 17 éch.) : p95 5236 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) — rapport entier (≤ 5 000 lignes) en CSV neutralisé (VF-24) |
| `GET /api/v1/pilotage/rapports/couts/export.pdf` | T1 | 2 s | VF-34, 6 déc. 2026 : 10 util. (`vf24`, 17 éch.) : p95 4909 ms ✘ (p95 > 2000 ms) — rapport entier (≤ 5 000 lignes) en PDF/A-2b balisé (VF-24) |
| `GET /api/v1/pilotage/tableau-de-bord` | T1 | 2 s | VF-34b, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 33 éch.) : p95 1179 ms ✔ · VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 74 éch.) : p95 4784 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) · charge 100 util. (`vf34-charge`, 150 éch.) : p95 4185 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) · 10 util. (`vf25`, 1215 éch.) : p95 4150 ms ✘ (p95 > 2000 ms) — ≤ 8 indicateurs sur ≤ 200 sites, chacun sous les bornes de sa source (coûts : un rapport borné par période, deux au profil direction ; inventaire ≤ 6 000 positions par site ; commandes, cycles : une requête agrégée) ; une source en échec rend son seul indicateur indisponible (VF-25, ADR 0141) |
| `GET /api/v1/synchronisation/sites` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 15 éch.) : p95 112 ms ✔ · charge 100 util. (`vf34-charge`, 30 éch.) : p95 90 ms ✔ · 10 util. (`vf15`, 6079 éch.) : p95 123 ms ✔ — sites actifs du tenant (≤ 200) filtrés par la portée de `synchronisation.synchroniser` (VF-15) |
| `GET /api/v1/synchronisation/sites/{siteId}/paquet` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 187 éch.) : p95 153 ms ✔ · charge 100 util. (`vf34-charge`, 379 éch.) : p95 122 ms ✔ · 10 util. (`vf15`, 6077 éch.) : p95 182 ms ✔ — données d'un site pour la tablette : ≤ 50 réceptions en cours (deux requêtes), motifs de retour, une prise (≤ 6 000 lignes et leurs denrées) (VF-15, ADR 0153) ; registres selon les permissions : lieux du site, journée de production du jour, registre de congélation (≤ 100 surplus congelables, ≤ 100 au congélateur), denrées à inscrire en lot (≤ 500) (VF-40, ADR 0168) |
| `POST /api/v1/synchronisation/lots` | T1 | 2 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 187 éch.) : p95 143 ms ✔ · charge 100 util. (`vf34-charge`, 376 éch.) : p95 102 ms ✔ · 10 util. (`vf15`, 11595 éch.) : p95 161 ms ✔ — 1 à 100 saisies rejouées dans l'ordre, une transaction par saisie (clé réservée `ON CONFLICT DO NOTHING`, puis commande du module cible) ; un lot nominal de 10 saisies vise 500 ms (VF-15, ADR 0102, 0153) ; sept types de saisie dont les registres de production, de congélation et les lots, chacun délégué à la commande de son module, conflit par instant de dernière saisie lu (VF-40, ADR 0168) |
| `GET /api/v1/synchronisation/parametres` | L1 | 150 ms | à mesurer (`vf40`) — durée hors ligne du tenant, ses bornes et sa version (`ETag`) ; défaut de 72 h sans ligne (VF-40, ADR 0168) |
| `PUT /api/v1/synchronisation/parametres` | E1 | 500 ms | à mesurer — remplacement de la durée à la version lue (`If-Match`), journal de configuration (VF-40, ADR 0168) |
| `GET /api/v1/pilotage/tableau-de-bord` | T1 | 2 s | VF-34b, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 33 éch.) : p95 1179 ms ✔ · VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 74 éch.) : p95 4784 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) · charge 100 util. (`vf34-charge`, 150 éch.) : p95 4185 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) · 10 util. (`vf25`, 1215 éch.) : p95 4150 ms ✘ (p95 > 2000 ms) — ≤ 10 indicateurs sur ≤ 200 sites, chacun sous les bornes de sa source (coûts : un rapport borné par période, deux au profil direction ; inventaire ≤ 6 000 positions par site ; commandes, cycles : une requête agrégée ; alertes : le calcul des alertes ci-dessous ; budget : la consommation publiée des budgets des sites permis, VF-52) ; la composition vient du profil du rôle (≤ 20 profils lus) ; une source en échec rend son seul indicateur indisponible (VF-25, ADR 0141) |
| `GET /api/v1/pilotage/alertes` | T1 | 2 s | VF-34b, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 32 éch.) : p95 577 ms ✔ · VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 74 éch.) : p95 7017 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) · charge 100 util. (`vf34-charge`, 149 éch.) : p95 5364 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) · 10 util. (`vf14`, 271 éch.) : p95 7852 ms ✘ (p95 > 2000 ms, p99 > 5000 ms) — alertes calculées à la lecture sur ≤ 200 sites, une transaction en lecture seule, une lecture par source pour tous les sites (ADR 0163) : par site, ≤ 100 lots, ≤ 100 produits congelés, ≤ 100 surplus à échéance, ≤ 6 000 positions, 7 jours de pertes ; accusés lus en une requête (≤ 20 000 clés) ; une page de ≤ 100 alertes ; une source en échec est annoncée sans éteindre les autres (VF-14, ADR 0149) |
| `POST /api/v1/pilotage/alertes/accuses` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf14`, 82 éch.) : p95 830 ms ✘ (p95 > 500 ms, p99 > 1000 ms) — recalcul des alertes du seul site désigné, puis un ajout (VF-14, ADR 0150) |
| `GET /api/v1/pilotage/alertes/parametres` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 103 éch.) : p95 111 ms ✔ · charge 100 util. (`vf34-charge`, 207 éch.) : p95 78 ms ✔ · 10 util. (`vf14`, 352 éch.) : p95 175 ms ✔ — 5 réglages, ≤ 500 niveaux critiques nommés en une lecture du catalogue (VF-14) |
| `PUT /api/v1/pilotage/alertes/parametres` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf14`, 352 éch.) : p95 291 ms ✔ — écriture conditionnelle, réglages et ≤ 500 niveaux remplacés (VF-14, ADR 0040) |
| `GET /api/v1/pilotage/alertes/denrees` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf14`, 351 éch.) : p95 165 ms ✔ — ≤ 20 denrées actives du catalogue dont le nom ou le code contient le texte (VF-14) |
| `GET /api/v1/pilotage/alertes/abonnements/moi` | L2 | 300 ms | à mesurer (fin de semaine, `vf50`) — ≤ 50 cibles ; types lisibles par site calculés des permissions, sans lire les sources (VF-50) |
| `PUT /api/v1/pilotage/alertes/abonnements/moi` | E1 | 500 ms | à mesurer (fin de semaine, `vf50`) — ≤ 50 cibles validées puis remplacées en une transaction (VF-50, ADR 0178) |
| `GET /api/v1/pilotage/alertes/avis` | L2 | 300 ms | à mesurer (fin de semaine, `vf50`) — une page de ≤ 100 avis du destinataire (index destinataire, émission) et le compte des non lus (VF-50) |
| `GET /api/v1/pilotage/alertes/avis/non-lus` | L1 | 150 ms | à mesurer (fin de semaine, `vf56`) — un compte sur l'index partiel des avis non lus du destinataire ; lu par l'en-tête de chaque écran, au plus une fois par minute et par session visible, puis après chaque avis marqué lu (VF-56, ADR 0184) |
| `GET /api/v1/pilotage/alertes/avis/non-lus/flux` | L1 | 150 ms | à mesurer (`vf77`, délai jusqu'au premier nombre) — flux SSE du compteur : ouverture et premier nombre (même compte que la route précédente), puis un nombre à chaque émission ou lecture d'un avis du destinataire, un battement toutes les 25 s ; fermé à l'échéance du jeton ou après 15 min ; ≤ 5 flux par personne et ≤ 1 000 par instance (429 au-delà) (VF-77, ADR 0194) |
| `GET /api/v1/pilotage/alertes/avis/canal` | L1 | 150 ms | à mesurer (fin de semaine, `vf59`) — le canal de la personne (clé unique tenant, destinataire), l'adresse de son compte local relue (une requête indexée) et le plafond du tenant ; lu à l'ouverture de la liste des alertes (VF-59, ADR 0186) |
| `PUT /api/v1/pilotage/alertes/avis/canal` | E1 | 500 ms | à mesurer — consentement ou retrait : une lecture de l'adresse et une écriture du canal de la personne (VF-59, ADR 0186) |
| `GET /api/v1/pilotage/alertes/avis/plafond-courriels` | L1 | 150 ms | à mesurer — une ligne de paramètres du tenant, défaut de 4 sans ligne (VF-59, ADR 0186) |
| `PUT /api/v1/pilotage/alertes/avis/plafond-courriels` | E1 | 500 ms | à mesurer — une écriture et une entrée au journal de configuration (VF-59, ADR 0186) |
| `POST /api/v1/pilotage/alertes/avis/{id}/lecture` | E1 | 500 ms | à mesurer (fin de semaine, `vf50`) — une mise à jour conditionnelle de l'avis du destinataire (VF-50) |
| `GET /api/v1/pilotage/alertes/abonnements/roles` | L2 | 300 ms | à mesurer (fin de semaine, `vf50`) — ≤ 200 rôles, ≤ 200 sites, ≤ 10 000 cibles (VF-50) |
| `PUT /api/v1/pilotage/alertes/abonnements/roles/{roleId}` | E1 | 500 ms | à mesurer (fin de semaine, `vf50`) — ≤ 50 cibles remplacées et une entrée au journal de configuration (VF-50, ADR 0178) |
| `GET /api/v1/pilotage/anomalies` | T1 | 2 s | VF-34b, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 42 éch.) : p95 640 ms ✔ · VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 104 éch.) : p95 4063 ms ✘ (p95 > 2000 ms) · charge 100 util. (`vf34-charge`, 209 éch.) : p95 3902 ms ✘ (p95 > 2000 ms) · 10 util. (`vf31`, 666 éch.) : p95 2856 ms ✘ (p95 > 2000 ms) — anomalies calculées à la lecture sur ≤ 200 sites et une fenêtre ≤ 30 jours, une transaction en lecture seule, une lecture par détecteur pour tous les sites (ADR 0163) : par site, ≤ 5 000 saisies tracées, présences et portions sur la fenêtre et ≤ 90 jours d'historique ; rôles des auteurs en une lecture ; traitements lus en une requête ; une page de ≤ 100 anomalies ; un détecteur en échec est annoncé sans éteindre les autres (VF-31, ADR 0155) ; VF-60 : prix facturés hors prix convenu, une lecture publiée de la finance pour tous les sites (≤ 1 500 factures de la fenêtre, réceptions par lots de 300, prix une lecture par facture, ADR 0187), plan `vf60` à jouer |
| `POST /api/v1/pilotage/anomalies/traitements` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf31`, 217 éch.) : p95 242 ms ✔ — recalcul des anomalies du seul site désigné, puis un ajout (registre en ajout seul, VF-31, ADR 0155) |
| `GET /api/v1/pilotage/anomalies/parametres` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf31`, 1392 éch.) : p95 61 ms ✘ (1392 assertions) — 4 réglages versionnés (VF-31) |
| `PUT /api/v1/pilotage/anomalies/parametres` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf31`, 1391 éch.) : p95 62 ms ✘ (1391 assertions) — écriture conditionnelle (`If-Match`), 4 réglages remplacés, journal de configuration (VF-31, ADR 0040) |
| `GET /api/v1/integration/reprises/types` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf29`, 10093 éch.) : p95 51 ms ✔ — gabarits publiés par les modules cibles, en mémoire (VF-29) |
| `GET /api/v1/integration/reprises/types/{type}/gabarit` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf29`, 10089 éch.) : p95 50 ms ✔ — en-tête CSV fr-CA ou en-CA (VF-29) |
| `GET /api/v1/integration/reprises/lots` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf29`, 10086 éch.) : p95 60 ms ✔ — lots du tenant paginés, sans le fichier, par `lot_reprise_recents_ix` (VF-29) |
| `GET /api/v1/integration/reprises/lots/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — lot, compteurs et `ETag` (VF-29) |
| `GET /api/v1/integration/reprises/lots/{id}/lignes` | L2 | 300 ms | à mesurer (fin de semaine) — lignes paginées et filtrées par statut, erreurs de la page en une requête (VF-29) |
| `GET /api/v1/integration/reprises/lots/{id}/rapport.csv` | T1 | 2 s | à mesurer (fin de semaine) — rapport entier (≤ 5 000 lignes) en CSV neutralisé (VF-29) |
| `POST /api/v1/integration/reprises/lots` | T1 | 2 s | VF-34, 6 déc. 2026 : 10 util. (`vf29`, 360 éch.) : p95 422 ms ✔ — fichier ≤ 1 Mio et ≤ 5 000 lignes lu et validé par le module cible sans rien écrire hors du lot (VF-29, ADR 0136) |
| `POST /api/v1/integration/reprises/lots/{id}/application` | T1 | 5 s | à mesurer (fin de semaine) — lot entier écrit en une transaction par les commandes du module cible (≤ 5 000 lignes), rejouable (VF-29, ADR 0136) |
| `GET /api/v1/integration/protocoles` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 5118 éch.) : p95 38 ms ✔ — stratégies d'échange déployées, en mémoire (VF-28) |
| `GET /api/v1/integration/fournisseurs-connectables` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 5117 éch.) : p95 43 ms ✔ — fournisseurs du tenant lus par l'organisation (VF-28) |
| `GET /api/v1/integration/hotes-autorises` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 5116 éch.) : p95 43 ms ✔ — une ligne par tenant et `ETag` (VF-28, ADR 0157) |
| `PUT /api/v1/integration/hotes-autorises` | E1 | 500 ms | à mesurer (fin de semaine) — liste remplacée sur la version lue, journalisée (VF-28) |
| `GET /api/v1/integration/fournisseurs/{fournisseurId}/connecteur` | L1 | 150 ms | à mesurer (fin de semaine) — réglage, santé et `ETag` (VF-28) |
| `PUT /api/v1/integration/fournisseurs/{fournisseurId}/connecteur` | E1 | 500 ms | à mesurer (fin de semaine) — réglage sur la version lue, hôte vérifié, journalisé ; aucun appel réseau (VF-28) |
| `POST /api/v1/integration/fournisseurs/{fournisseurId}/connecteur/tirage` | T1 | 20 s | à mesurer avec le serveur fournisseur simulé — appel hors transaction borné par les délais (5 s connexion, 15 s réponse), puis chargement comme un fichier VF-03 (EF-09, ADR 0157) |
| `POST /api/v1/integration/fournisseurs/{fournisseurId}/connecteur/test` | T1 | 20 s | à mesurer avec le serveur fournisseur simulé — un appel `GET /sante` borné par les délais (VF-28) |
| `GET /api/v1/integration/connecteurs` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 5115 éch.) : p95 51 ms ✔ — tableau de bord paginé : réglage, santé et quarantaine de la page en trois requêtes (VF-28) |
| `GET /api/v1/integration/echanges` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 5115 éch.) : p95 46 ms ✔ — journal paginé par `echange_recents_ix` (VF-28) |
| `GET /api/v1/integration/envois-bons` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 5114 éch.) : p95 46 ms ✔ — envois paginés par `envoi_bon_recents_ix` (EF-37) |
| `POST /api/v1/integration/envois-bons/{id}/relance` | E1 | 500 ms | à mesurer (fin de semaine) — envoi abandonné remis en attente ; l'appel suit, hors transaction (EF-37) |
| `GET /api/v1/integration/financier/connecteur` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf27`, 5848 éch.) : p95 51 ms ✔ — réglage, santé, prochains chargements, fraîcheur (deux requêtes `max`) et `ETag` (VF-27) |
| `PUT /api/v1/integration/financier/connecteur` | E1 | 500 ms | à mesurer (fin de semaine) — réglage sur la version lue, deux hôtes vérifiés, journalisé ; aucun appel réseau (VF-27) |
| `POST /api/v1/integration/financier/connecteur/test` | T1 | 20 s | à mesurer avec le serveur comptable simulé — jeton OAuth 2.0 (Basic ou corps selon le profil) puis `GET $metadata` et présence de chaque collection du profil, bornés par les délais (VF-27, VF-47, ADR 0161, 0175) |
| `GET /api/v1/integration/financier/connecteur/profil` | L1 | 150 ms | à mesurer (plan `vf47`) — une ligne par tenant ou le défaut, 23 noms et `ETag` (VF-47) |
| `PUT /api/v1/integration/financier/connecteur/profil` | E1 | 500 ms | à mesurer (fin de semaine) — 23 noms validés, remplacement sur la version lue sous verrou de ligne, journalisé ; aucun appel réseau (VF-47) |
| `GET /api/v1/integration/financier/protocoles` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf27`, 5846 éch.) : p95 39 ms ✔ — stratégies comptables déployées, en mémoire (VF-27) |
| `GET /api/v1/integration/financier/correspondances` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf27`, 5845 éch.) : p95 47 ms ✔ — correspondances paginées par clé primaire (VF-27) |
| `PUT /api/v1/integration/financier/correspondances` | E1 | 500 ms | à mesurer (fin de semaine) — objet interne vérifié, unicité par type, journalisée (VF-27) |
| `DELETE /api/v1/integration/financier/correspondances` | E1 | 500 ms | à mesurer (fin de semaine) — retrait journalisé (VF-27) |
| `GET /api/v1/integration/financier/objets-internes` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf27`, 5844 éch.) : p95 45 ms ✔ — sites ou fournisseurs du tenant lus par l'organisation (VF-27) |
| `GET /api/v1/integration/financier/envois` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf27`, 5841 éch.) : p95 47 ms ✔ — boîte d'envoi comptable paginée par `envoi_comptable_recents_ix` (VF-27) |
| `POST /api/v1/integration/financier/envois/{id}/relance` | E1 | 500 ms | à mesurer (fin de semaine) — envoi abandonné remis en attente ; l'appel suit, hors transaction (VF-27) |
| `GET /api/v1/integration/financier/chargements` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf27`, 5841 éch.) : p95 48 ms ✔ — chargements paginés par `chargement_comptable_recents_ix` (VF-27) |
| `GET /api/v1/integration/financier/chargements/{id}/rejets` | L2 | 300 ms | à mesurer (fin de semaine) — quarantaine d'un chargement paginée par rang (VF-27, ADR 0162) |
| `POST /api/v1/integration/financier/chargements` | T1 | 60 s | VF-34, 6 déc. 2026 : 10 util. (`vf27`, 2229 éch.) : p95 76 ms ✔ — lecture paginée (≤ 20 pages, ≤ 5 000 lignes) hors transaction, puis une transaction par ligne importée (VF-27, ADR 0162) ; `complet=true` relit tout l'échange sans repère, même bornes (VF-41) ; en profil `perf`, serveur comptable simulé aux volumes réglables (`vinafood.integration.comptable.simulation.*`) |
| `GET /api/v1/integration/avis-livraison` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 5113 éch.) : p95 45 ms ✔ — avis paginés et filtrés par portée de sites (EF-41) |
| `GET /api/v1/integration/avis-livraison/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — avis et commande (≤ 500 lignes) comparés en mémoire (EF-41) |
| `POST /api/v1/integration/avis-livraison` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 4304 éch.) : p95 38 ms ✘ (4304 assertions) — route entrante d'un fournisseur : signature HMAC, corps ≤ 256 Kio, rattachement et comparaison, une transaction (EF-41, ADR 0158) |
| `GET /api/v1/catalogue/references` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf02`, 4797 éch.) : p95 93 ms ✔ — catégories, unités et allergènes des catalogues désignés, fournisseurs du tenant (VF-02) |
| `GET /api/v1/catalogue/denrees` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf02`, 9592 éch.) : p95 100 ms ✔ — page de denrées filtrée en base (recherche, catégorie, allergène), 2 000 denrées par tenant de mesure (VF-02) |
| `POST /api/v1/catalogue/denrees` | E1 | 500 ms | à mesurer (fin de semaine) — création d'une denrée, journalisée (VF-02) |
| `GET /api/v1/catalogue/denrees/{id}` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf02`, 4790 éch.) : p95 80 ms ✔ — fiche complète, `ETag` et pourcentages de la valeur quotidienne (VF-02) |
| `PUT /api/v1/catalogue/denrees/{id}` | E1 | 500 ms | à mesurer (fin de semaine) — fiche et allergènes sous `If-Match` (VF-02) |
| `PUT /api/v1/catalogue/denrees/{id}/valeurs-nutritives` | E1 | 500 ms | à mesurer (fin de semaine) — valeurs nutritives sous `If-Match` (VF-02) |
| `PUT /api/v1/catalogue/denrees/{id}/conversions` | E1 | 500 ms | à mesurer (fin de semaine) — conversions vers l'unité principale sous `If-Match` (VF-02) |
| `POST /api/v1/catalogue/denrees/{id}/articles` | E1 | 500 ms | à mesurer (fin de semaine) — article d'un fournisseur sous `If-Match` (VF-02) |
| `POST /api/v1/catalogue/denrees/{id}/articles/{articleId}/retrait` | E1 | 500 ms | à mesurer (fin de semaine) — retrait d'un article sous `If-Match` (VF-02) |
| `POST /api/v1/catalogue/denrees/{id}/retrait` | E1 | 500 ms | à mesurer (fin de semaine) — retrait d'une denrée sous `If-Match` (VF-02) |
| `GET /api/v1/tarification/references` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 256 éch.) : p95 117 ms ✔ · charge 100 util. (`vf34-charge`, 496 éch.) : p95 99 ms ✔ · 10 util. (`vf03-prix-contrats`, 2320 éch.) : p95 98 ms ✔ — fournisseurs et sites du tenant (VF-03) ; périmètre de l'utilisateur, et pour un chef de site les fournisseurs des contrats de ses sites (requête `DISTINCT` par `site_contrat_site_ix`, 0,5 ms sur 2 000 contrats) (VF-03b) |
| `GET /api/v1/tarification/parametres` | L1 | 150 ms | à mesurer (fin de semaine) — seuil de variation du tenant (25 % par défaut) et `ETag` (VF-03) |
| `PUT /api/v1/tarification/parametres` | E1 | 500 ms | à mesurer (fin de semaine) — seuil sous `If-Match`, journal de configuration (VF-03) |
| `GET /api/v1/tarification/quarantaine` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 167 éch.) : p95 137 ms ✔ · charge 100 util. (`vf34-charge`, 325 éch.) : p95 104 ms ✔ · 10 util. (`vf03-prix-contrats`, 4429 éch.) : p95 83 ms ✔ — résumé : lignes en quarantaine, listes en examen et rejetées, compté par `liste_prix_etat_ix` (VF-03) |
| `POST /api/v1/tarification/listes-prix` | T1 | 2 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 164 éch.) : p95 266 ms ✔ · charge 100 util. (`vf34-charge`, 321 éch.) : p95 263 ms ✔ · 10 util. (`vf03-prix-contrats`, 53 éch.) : p95 2516 ms ✘ (p95 > 2000 ms) — fichier CSV de 5 000 lignes (≤ 1 Mio) : contrôle aux frontières, articles du fournisseur, prix en vigueur à la date, liste, lignes et prix dans une transaction (VF-03, ADR 0112) |
| `GET /api/v1/tarification/listes-prix` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 259 éch.) : p95 141 ms ✔ · charge 100 util. (`vf34-charge`, 509 éch.) : p95 105 ms ✔ · 10 util. (`vf03-prix-contrats`, 8688 éch.) : p95 90 ms ✔ — page de listes, filtres fournisseur et quarantaine, fin de période déduite de la liste suivante ; 52 listes par tenant de mesure (VF-03) ; périmètre fournisseur ou sites : filtre `fournisseur_id IN` en base par `liste_prix_fournisseur_ix`, plus une lecture des fournisseurs des contrats pour un chef de site ; groupes « périmètre » du plan (VF-03b) |
| `GET /api/v1/tarification/listes-prix/{id}` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf03-prix-contrats`, 3179 éch.) : p95 79 ms ✔ — fiche d'une liste et `ETag` (VF-03) |
| `GET /api/v1/tarification/listes-prix/{id}/lignes` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf03-prix-contrats`, 3175 éch.) : p95 97 ms ✔ — page de lignes dans l'ordre du fichier, filtre par statut, erreurs par colonne (VF-03) |
| `POST /api/v1/tarification/listes-prix/{id}/lignes/{numero}/acceptation` | E1 | 500 ms | à mesurer (fin de semaine) — ligne en quarantaine acceptée sous `If-Match`, prix ajouté (VF-03) |
| `POST /api/v1/tarification/listes-prix/{id}/lignes/{numero}/rejet` | E1 | 500 ms | à mesurer (fin de semaine) — ligne en quarantaine rejetée avec motif sous `If-Match` (VF-03) |
| `GET /api/v1/tarification/contrats` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 91 éch.) : p95 136 ms ✔ · charge 100 util. (`vf34-charge`, 177 éch.) : p95 113 ms ✔ · 10 util. (`vf03-prix-contrats`, 4252 éch.) : p95 92 ms ✔ — page de contrats d'approvisionnement, filtre fournisseur (VF-03) |
| `POST /api/v1/tarification/contrats` | E1 | 500 ms | à mesurer (fin de semaine) — contrat, sites desservis (≤ 200), journal de configuration (VF-03) |
| `GET /api/v1/tarification/contrats/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — fiche, sites, prix convenus (≤ 500) et `ETag` (VF-03) |
| `POST /api/v1/tarification/contrats/{id}/prix-convenus` | E1 | 500 ms | à mesurer (fin de semaine) — prix convenu sous `If-Match`, journal de configuration (VF-03) |
| `GET /api/v1/recette/references` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04-recettes`, 2403 éch.) : p95 165 ms ✔ — types de plats, modes de cuisson, ustensiles et unités des catalogues désignés (VF-04) |
| `GET /api/v1/recette/denrees` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04-recettes`, 374 éch.) : p95 107 ms ✔ — denrées actives proposées à la saisie (recherche de 2 à 60 caractères) et leurs unités convertibles (VF-04) |
| `GET /api/v1/recette/recettes` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 136 éch.) : p95 225 ms ✔ · charge 100 util. (`vf34-charge`, 267 éch.) : p95 154 ms ✔ · 10 util. (`vf04-recettes`, 4804 éch.) : p95 178 ms ✔ — page du bottin, filtres nom (sans égard à la casse), type de plat, état et allergène exclu ; 1 500 recettes par tenant de mesure (VF-04) |
| `POST /api/v1/recette/recettes` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04-recettes`, 374 éch.) : p95 170 ms ✔ · 10 util. (`vf04b-photos`, 176 éch.) : p95 53 ms ✔ — fiche et premier brouillon, unicité du mets (VF-04) |
| `GET /api/v1/recette/recettes/{id}` | L1 | 150 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 135 éch.) : p95 126 ms ✔ · charge 100 util. (`vf34-charge`, 264 éch.) : p95 105 ms ✔ · 10 util. (`vf04-recettes`, 2775 éch.) : p95 116 ms ✔ — fiche, historique des versions et `ETag` (VF-04) |
| `PUT /api/v1/recette/recettes/{id}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04-recettes`, 374 éch.) : p95 187 ms ✔ — nom et type de plat sous `If-Match` (VF-04) |
| `POST /api/v1/recette/recettes/{id}/versions` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04-recettes`, 372 éch.) : p95 204 ms ✔ — brouillon copié de la version active sous `If-Match` (VF-04) |
| `GET /api/v1/recette/recettes/{id}/versions/{numero}` | L1 | 150 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 133 éch.) : p95 140 ms ✔ · charge 100 util. (`vf34-charge`, 260 éch.) : p95 119 ms ✔ · 10 util. (`vf04-recettes`, 4797 éch.) : p95 141 ms ✔ — version, rendement, allergènes calculés des denrées et mise à l'échelle avec conversion d'unités (≤ 60 ingrédients) (VF-04) ; variante d'un gabarit `substitution=rang:denrée` (≤ 60 choix) : contenu effectif, composantes et denrées des substituts lues en une requête (≤ 660 denrées) (VF-05) |
| `PUT /api/v1/recette/recettes/{id}/brouillon` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04-recettes`, 374 éch.) : p95 219 ms ✔ — contenu complet du brouillon remplacé sous `If-Match` (≤ 60 ingrédients) (VF-04) |
| `POST /api/v1/recette/recettes/{id}/brouillon/activation` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04-recettes`, 373 éch.) : p95 213 ms ✔ — brouillon activé, version active remplacée, journal de configuration (VF-04) |
| `GET /api/v1/recette/recettes/{id}/photos` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04b-photos`, 175 éch.) : p95 53 ms ✔ — album d'une recette, au plus 10 photographies (VF-04b) |
| `POST /api/v1/recette/recettes/{id}/photos` | T1 | 2 s | VF-34, 6 déc. 2026 : 10 util. (`vf04b-photos`, 176 éch.) : p95 2251 ms ✘ (p95 > 2000 ms) — binaire ≤ 5 Mio lu, décodé (sous-échantillonné au-delà de 2 048 px), réorienté, réencodé sans métadonnées et déposé au stockage ; ajout du rang (VF-04b, ADR 0117) |
| `GET /api/v1/recette/recettes/{id}/photos/{photoId}/contenu` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04b-photos`, 175 éch.) : p95 40 ms ✔ — binaire réencodé lu du stockage, en cache privé du navigateur un jour (VF-04b) |
| `PUT /api/v1/recette/recettes/{id}/photos/{photoId}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04b-photos`, 175 éch.) : p95 67 ms ✔ — texte de remplacement sur la version lue (`If-Match`), journal de configuration (VF-04b) |
| `DELETE /api/v1/recette/recettes/{id}/photos/{photoId}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf04b-photos`, 175 éch.) : p95 54 ms ✔ — ligne retirée, puis binaire (VF-04b) |
| `GET /api/v1/recette/nutrition/parametres` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf05b-nutrition`, 1 éch.) : p95 19 ms ✔ — unité « gramme » désignée et version du paramètre (VF-05b) |
| `PUT /api/v1/recette/nutrition/parametres` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf05b-nutrition`, 1 éch.) : p95 46 ms ✘ (1 assertions) — unité en vigueur contrôlée, paramètre remplacé sous `If-Match`, journal de configuration (VF-05b, ADR 0118) |
| `GET /api/v1/recette/recettes/{id}/versions/{numero}/nutrition` | L2 | 300 ms | à mesurer (plan `vf05b-nutrition`) — contenu effectif de la version ou de la variante (≤ 60 ingrédients), conversions et valeurs des denrées lues en une requête du catalogue, somme en mémoire, arrondis et % VQ (VF-05b) |
| `GET /api/v1/couts/recettes` | L3 | 1 s | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 132 éch.) : p95 277 ms ✔ · charge 100 util. (`vf34-charge`, 259 éch.) : p95 219 ms ✔ · 10 util. (`vf06-couts`, 4650 éch.) : p95 229 ms ✔ — page de recettes actives chiffrées au site et à la date : compositions, denrées, articles conditionnés et prix en vigueur lus une fois par page (taille ≤ 100 acceptée, ≤ 6 000 denrées), un seul arrondi, intervalles (VF-06) |
| `GET /api/v1/couts/sites/{siteId}/fournisseurs` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf06-couts`, 4644 éch.) : p95 103 ms ✔ — fournisseurs des contrats non échus qui desservent le site, nommés (VF-06) |
| `GET /api/v1/couts/intervalles` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf06-couts`, 5623 éch.) : p95 79 ms ✔ — bornes du coût par portion, une par type de plat borné (VF-06) |
| `PUT /api/v1/couts/intervalles/{typePlatId}` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf06-couts`, 983 éch.) : p95 135 ms ✔ — bornes d'un type de plat sous `If-Match`, journal de configuration (VF-06) |
| `GET /api/v1/approvisionnement/sites/{siteId}/besoins` | L3 | 1 s | VF-34, 6 déc. 2026 : 10 util. (`vf09-commandes`, 5266 éch.) : p95 148 ms ✔ — besoins d'une période de 1 à 31 jours calculés à la lecture : menus approuvés, présences prévues, recettes et conversions lues par lots, stock (0 jusqu'à VF-11) et commandes envoyées en attente (VF-09, ADR 0122) |
| `GET /api/v1/approvisionnement/sites/{siteId}/fournisseurs` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf09-commandes`, 5739 éch.) : p95 92 ms ✔ — fournisseurs sous contrat au site le jour donné (VF-09) |
| `GET /api/v1/approvisionnement/commandes` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf09-commandes`, 10519 éch.) : p95 77 ms ✔ — page de commandes filtrée par site, fournisseur et état, bilan (montant, lignes) agrégé en base ; portée des sites ou du fournisseur rattaché (VF-09) |
| `POST /api/v1/approvisionnement/commandes` | T1 | 2 s | VF-34, 6 déc. 2026 : 10 util. (`vf09-commandes`, 477 éch.) : p95 164 ms ✔ — préparation : calcul des besoins, offres du fournisseur au jour de livraison, numéro du compteur, commande et lignes (≤ 500) dans une transaction (VF-09) |
| `GET /api/v1/approvisionnement/commandes/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — commande, lignes et `ETag` (VF-09) |
| `PUT /api/v1/approvisionnement/commandes/{id}/lignes/{denreeId}` | E1 | 500 ms | à mesurer (fin de semaine) — quantité commandée sous `If-Match`, mise à jour conditionnelle (VF-09) |
| `POST /api/v1/approvisionnement/commandes/{id}/soumission` | E1 | 500 ms | à mesurer (fin de semaine) — soumission sous `If-Match` (VF-09) |
| `POST /api/v1/approvisionnement/commandes/{id}/validation` | E1 | 500 ms | à mesurer (fin de semaine) — validation par une autre personne, événement `BonDeCommandeEmis` et avis préparé dans la boîte d'envoi, même transaction (VF-09) |
| `POST /api/v1/approvisionnement/commandes/{id}/retour` | E1 | 500 ms | à mesurer (fin de semaine) — retour au chef avec commentaire sous `If-Match` (VF-09) |
| `GET /api/v1/approvisionnement/commandes/{id}/bon` | T1 | 2 s | à mesurer (fin de semaine) — bon PDF/A-2b balisé rendu à la demande, ≤ 500 lignes (VF-09) |
| `GET /api/v1/approvisionnement/fournisseurs/{fournisseurId}/canal` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf09-commandes`, 477 éch.) : p95 83 ms ✔ — canal d'envoi du fournisseur et `ETag` (VF-09) |
| `PUT /api/v1/approvisionnement/fournisseurs/{fournisseurId}/canal` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf09-commandes`, 476 éch.) : p95 112 ms ✔ — courriel du canal sous `If-Match`, journal de configuration (VF-09) |
| `GET /api/v1/approvisionnement/receptions` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 187 éch.) : p95 109 ms ✔ · charge 100 util. (`vf34-charge`, 382 éch.) : p95 84 ms ✔ · 10 util. (`vf10-receptions`, 10501 éch.) : p95 124 ms ✔ — page des commandes envoyées visibles et état de leur réception, lu pour la page seulement (VF-10) |
| `GET /api/v1/approvisionnement/receptions/references` | L1 | 150 ms | VF-34, 6 déc. 2026 : 10 util. (`vf10-receptions`, 5244 éch.) : p95 117 ms ✔ — motifs de retour du catalogue désigné (VF-10) |
| `GET /api/v1/approvisionnement/commandes/{id}/reception` | L1 | 150 ms | à mesurer (plan `vf10-receptions`) — commande, articles attendus, dernier constat de chaque article, demande de remboursement et `ETag` (VF-10) |
| `POST /api/v1/approvisionnement/commandes/{id}/reception` | E1 | 500 ms | à mesurer (fin de semaine) — commencement avec le bon de livraison, articles figés (VF-10, ADR 0130) |
| `PUT /api/v1/approvisionnement/commandes/{id}/reception/lignes/{denreeId}` | E1 | 500 ms | à mesurer (fin de semaine) — constat d'un article en ajout seul sous `If-Match` (VF-10) |
| `POST /api/v1/approvisionnement/commandes/{id}/reception/attestation` | T1 | 2 s | à mesurer (fin de semaine) — attestation sous `If-Match` : réception figée, mouvements `ENTREE` de l'inventaire (verrou du site), demande de remboursement et avis dans la boîte d'envoi, même transaction (VF-10, ADR 0130) |
| `GET /api/v1/referentiels/catalogues` | L2 | 300 ms | 1 util. : 14 ms ✔ · nominal : 37 ms ✔ |
| `POST /api/v1/referentiels/catalogues` | E1 | 500 ms | 1 util. : 14 ms ✔ · nominal : 40 ms ✔ · VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 2 éch.) : p95 329 ms ✔ |
| `GET /api/v1/referentiels/catalogues/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — version courante et `ETag` (VM-03) |
| `PUT /api/v1/referentiels/catalogues/{id}` | E1 | 500 ms | à mesurer (fin de semaine) — libellés d'un catalogue sous `If-Match` (VM-03) |
| `GET /api/v1/referentiels/catalogues/{id}/valeurs` | L2 | 300 ms | 1 util. : 21 ms ✔ · nominal : 63 ms ✔ |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs` | E1 | 500 ms | 1 util. : 20 ms ✔ · nominal : 66 ms ✔ · VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 103 éch.) : p95 162 ms ✔ · charge 100 util. (`vf34-charge`, 205 éch.) : p95 144 ms ✔ |
| `PUT /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}` | E1 | 500 ms | 1 util. : 21 ms ✔ · nominal : 63 ms ✔ |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/retrait` | E1 | 500 ms | 1 util. : 19 ms ✔ · nominal : 65 ms ✔ |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/suspension` | E1 | 500 ms | à mesurer (fin de semaine) — suspension d'une valeur |
| `POST /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/reactivation` | E1 | 500 ms | à mesurer (fin de semaine) — réactivation d'une valeur |
| `GET /api/v1/referentiels/catalogues/{id}/correspondances` | L2 | 300 ms | 1 util. : 94 ms ✔ · nominal : 157 ms ✔ |
| `POST /api/v1/referentiels/catalogues/{id}/correspondances` | E1 | 500 ms | 1 util. : 27 ms ✔ · nominal : 85 ms ✔ |
| `POST /api/v1/referentiels/catalogues/{id}/correspondances/{correspondanceId}/remplacement` | E1 | 500 ms | 1 util. : 29 ms ✔ · nominal : 85 ms ✔ |
| `GET /api/v1/referentiels/resolutions` | L1 | 150 ms | 1 util. : 11 ms ✔ · nominal : 37 ms ✔ |
| `POST /api/v1/integration/connecteurs/{code}/messages` | E1 | 500 ms | à mesurer (fin de semaine) — chemin chaud de l’interface |
| `GET /api/v1/integration/connecteurs` | L2 | 300 ms | VF-34, 6 déc. 2026 : 10 util. (`vf28`, 5115 éch.) : p95 51 ms ✔ |
| `POST /api/v1/integration/connecteurs` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/integration/connecteurs/{id}/desactivation` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/integration/connecteurs/{id}/reactivation` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/integration/ecouteurs` | L1 | 150 ms | à mesurer (fin de semaine) — état en mémoire des écouteurs du tenant |
| `GET /api/v1/parcours/readmissions` | L2 | 300 ms | à mesurer (fin de semaine) — séjours sortis d'une période d'au plus 366 jours, détail paginé |
| `GET /api/v1/integration/exceptions` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/patients/{id}/sejours` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/patients/{id}/resultats` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/patients/{id}/antibiogrammes` | L2 | 300 ms | à mesurer (plan `vm05`, fin de semaine) — antibiogrammes de l'usager paginés par culture, toutes versions, libellés en vigueur (VM-05) |
| `GET /api/v1/patients/{id}/ligne-temps` | L3 | 1 s | à mesurer (plan `vm08`, fin de semaine) — ENF-24 (ligne du temps ≤ 1 s) : composition à la lecture de ports bornés et consignation de la consultation dans la même requête (VM-08, ADR 0049, ADR 0050) |
| `GET /api/v1/listes-travail` | L1 | 150 ms | à mesurer (plan `vm09`, fin de semaine) — listes visibles du tenant paginées en base, listes d'unité restreintes à la portée d'installation (VM-09) |
| `POST /api/v1/listes-travail` | E1 | 500 ms | à mesurer (fin de semaine) — création d'une liste : unité vérifiée dans la portée, nom unique (VM-09) |
| `GET /api/v1/listes-travail/options` | L1 | 150 ms | à mesurer (fin de semaine) — unités de la portée et spécialités des séjours en cours, deux référentiels bornés (VM-09) |
| `GET /api/v1/listes-travail/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — une liste et son ETag (VM-09) |
| `PUT /api/v1/listes-travail/{id}` | E1 | 500 ms | à mesurer (fin de semaine) — renommage, écriture conditionnelle (ADR 0040) |
| `GET /api/v1/patients/{id}/suivi` | L1 | 150 ms | à mesurer (fin de semaine) — responsable du suivi et son ETag (VM-09) |
| `POST /api/v1/patients/{id}/suivi` | E1 | 500 ms | à mesurer (fin de semaine) — prise en charge et entrée du journal chaîné dans la même transaction (VM-09) |
| `GET /api/v1/suivi/destinataires` | L2 | 300 ms | à mesurer (fin de semaine) — comptes actifs habilités, paginés en base (VM-09) |
| `GET /api/v1/listes-travail/{id}/usagers` | L3 | 1 s | à mesurer (plan `vm09`, fin de semaine) — ENF-24 : usagers composés à la lecture (séjours en cours de la portée ≤ 500, entrées ≤ 500, résumé groupé des alertes, suivis de la page), tri puis page (VM-09, ADR 0053) |
| `GET /api/v1/listes-travail/{id}/export` | L3 | 1 s | à mesurer (plan `vm09`, fin de semaine) — même composition, toutes les pages, classeur XLSX (VM-09) |
| `POST /api/v1/listes-travail/{id}/usagers` | E1 | 500 ms | à mesurer (fin de semaine) — ajout, retrait ou réinscription d'un usager (VM-09) |
| `PUT /api/v1/listes-travail/{id}/usagers/{patientId}` | E1 | 500 ms | à mesurer (fin de semaine) — annotation ou retrait, écriture conditionnelle (ADR 0040) |
| `PUT /api/v1/patients/{id}/suivi` | E1 | 500 ms | à mesurer (fin de semaine) — transfert du suivi et entrée du journal chaîné dans la même transaction (VM-09) |
| `ORU^R01 avec antibiogramme → accusé` | E1 | 500 ms | à mesurer (plan `vm05`, issue `TRAITE` ⇔ ACK AA vérifiée) — résultat, isolats et sensibilités traduits et versionnés dans l'unité de travail du message (VM-05) |
| `GET /api/v1/decision/alertes` | L2 | 300 ms | à mesurer (plan `vm10`, fin de semaine) — alertes paginées par rang de priorité puis dernier constat, filtres état, priorité, nouvelles du jour, usager (VM-10) |
| `GET /api/v1/decision/alertes/{id}` | L1 | 150 ms | à mesurer (plan `vm10`, fin de semaine) — une alerte et son ETag |
| `POST /api/v1/decision/alertes/{id}/vue` | E1 | 500 ms | à mesurer (plan `vm10`, fin de semaine) — écriture conditionnelle et ligne d'historique |
| `POST /api/v1/decision/alertes/{id}/report` | E1 | 500 ms | à mesurer (plan `vm10`, fin de semaine) |
| `POST /api/v1/decision/alertes/{id}/impertinence` | E1 | 500 ms | à mesurer (plan `vm10`, fin de semaine) |
| `GET /api/v1/decision/priorites` | L1 | 150 ms | à mesurer (plan `vm10`, fin de semaine) — échelle désignée au référentiel |
| `GET /api/v1/decision/strategies` | L1 | 150 ms | à mesurer (plan `vm10`, fin de semaine) — stratégies livrées, en mémoire |
| `GET /api/v1/decision/regles` | L2 | 300 ms | à mesurer (plan `vm10`, fin de semaine) — règles paginées par code et leurs versions, auteurs nommés |
| `GET /api/v1/decision/regles/{id}` | L1 | 150 ms | à mesurer (plan `vm10`, fin de semaine) |
| `POST /api/v1/decision/regles` | E1 | 500 ms | à mesurer (fin de semaine) — règle et premier brouillon, paramètres validés par la stratégie |
| `POST /api/v1/decision/regles/{id}/versions` | E1 | 500 ms | à mesurer (fin de semaine) — brouillon sur la version lue |
| `POST /api/v1/decision/regles/{id}/versions/{numero}/approbation` | E1 | 500 ms | à mesurer (fin de semaine) — quatre yeux |
| `POST /api/v1/decision/regles/{id}/versions/{numero}/refus` | E1 | 500 ms | à mesurer (fin de semaine) |
| `Dépistage d'un usager après validation de l'événement` | E1 | 500 ms | à mesurer (plan `vm10`, fin de semaine) — un usager de la boîte d'envoi évalué dans sa transaction (règles en vigueur, contexte borné à 90 j) ; l'alerte paraît au plus un intervalle de boîte (5 s) après l'accusé, que le dépistage ne retarde pas (VM-10, ADR 0048) |
| `GET /api/v1/decision/chirurgies` | L2 | 300 ms | à mesurer (plan `vm11`, fin de semaine) — cas chirurgicaux d'un usager ou d'une période, paginés (index `chirurgie_patient_ix`, `chirurgie_incision_ix`), auteurs nommés, types libellés (VM-11) |
| `GET /api/v1/decision/chirurgies/{id}` | L1 | 150 ms | à mesurer (plan `vm11`) — un cas et son ETag |
| `POST /api/v1/decision/chirurgies` | E1 | 500 ms | à mesurer (plan `vm11`) — usager vérifié, type du catalogue désigné, cas et inscription à la boîte du dépistage dans une transaction (ADR 0051) |
| `POST /api/v1/decision/chirurgies/{id}/annulation` | E1 | 500 ms | à mesurer (plan `vm11`) — écriture conditionnelle sur la version lue, réinscription au dépistage |
| `GET /api/v1/decision/types-chirurgie` | L1 | 150 ms | à mesurer (plan `vm11`) — catalogue désigné au référentiel |
| `GET /api/v1/decision/antibioprophylaxie/conformite` | T1 | 2 s | à mesurer (plan `vm11`, fin de semaine) — conformité d'un mois du jeu volume (≈ 400 chirurgies, borne 500) : un contexte clinique par usager opéré, chaque règle de prophylaxie en vigueur au jour de l'incision (ADR 0051) |
| `GET /api/v1/intervention/interventions` | L2 | 300 ms | à mesurer (plan `vm12`, fin de semaine) — interventions paginées de la plus récente à la plus ancienne, filtres usager, type, résultat, en attente ; libellés et auteurs habillés (VM-12) |
| `GET /api/v1/intervention/interventions/{id}` | L1 | 150 ms | à mesurer (plan `vm12`, fin de semaine) — une intervention, son historique (≤ 100 entrées) et son ETag |
| `GET /api/v1/intervention/catalogues` | L1 | 150 ms | à mesurer (plan `vm12`, fin de semaine) — types et résultats des catalogues désignés |
| `POST /api/v1/intervention/interventions` | E1 | 500 ms | à mesurer (plan `vm12`, groupe d'écriture, fin de semaine) — usager du jeu volume par recherche, intervention neuve par itération — consignation et, en réponse à une alerte, sa clôture « traitée » sur la version lue, dans une transaction avec la piste d'audit (VM-12, ADR 0052) |
| `POST /api/v1/intervention/interventions/{id}/suivis` | E1 | 500 ms | à mesurer (plan `vm12`, groupe d'écriture, fin de semaine) — sur la version 0 que le fil vient d'écrire (If-Match) — écriture conditionnelle de la projection et entrée ajoutée |
| `POST /api/v1/intervention/interventions/{id}/corrections` | E1 | 500 ms | à mesurer (plan `vm12`, groupe d'écriture, fin de semaine) — sur la version 1 laissée par le suivi (If-Match) — entrée motivée, même écriture |
| `GET /api/v1/intervention/modeles-notes` | L2 | 300 ms | à mesurer (plan `vm13`, fin de semaine) — modèles de note du tenant (≤ 200), par code (VM-13) |
| `GET /api/v1/intervention/types-documents` | L2 | 300 ms | à mesurer (plan `vm13`) — types de document du catalogue désigné, par ordre puis code (référentiel borné), proposés à la saisie d'un modèle (VM-13b) |
| `PUT /api/v1/intervention/parametres-notes/depot` | E1 | 500 ms | hors tir — stratégie de dépôt du tenant, écriture d'administration rare, journalisée (VM-13c, ADR 0060) |
| `PUT /api/v1/intervention/parametres-notes/signature` | E1 | 500 ms | hors tir — stratégie de signature du tenant, écriture d'administration rare, journalisée (VM-13d, ADR 0061) |
| `GET /api/v1/intervention/depots` | L2 | 300 ms | à mesurer (plan `vm13`) — dépôts du tenant, page indexée (tenant, création) pour les en attente ; interrogée par le système de dossier (VM-13c) |
| `GET /api/v1/intervention/depots/{id}/document` | T1 | 5 s | à mesurer (plan `vm13`) — PDF/A de la version déposée, rendu à la demande, divulgation consignée d'abord (VM-13c) |
| `POST /api/v1/intervention/depots/{id}/accuse` | E1 | 500 ms | à mesurer (plan `vm13`) — accusé de récupération sous verrou de ligne (VM-13c) |
| `POST /api/v1/intervention/depots/{id}/rejeu` | E1 | 500 ms | hors tir — rejeu d'un dépôt en échec par l'administration des interfaces (VM-13c) |
| `GET /api/v1/intervention/notes/{id}/depots` | L1 | 150 ms | à mesurer (plan `vm13`) — dépôts d'une note, au plus un par version signée (VM-13c) |
| `POST /api/v1/intervention/modeles-notes` | E1 | 500 ms | à mesurer (plan `vm13`, groupe d'écriture) — validation du corps (variables fermées) et du type de document au catalogue désigné, borne de 200 sous verrou du tenant |
| `PUT /api/v1/intervention/modeles-notes/{id}` | E1 | 500 ms | à mesurer (plan `vm13`) — écriture conditionnelle sur la version lue (If-Match) |
| `GET /api/v1/intervention/parametres-notes` | L1 | 150 ms | à mesurer (plan `vm13`) — type d'identifiant imprimé comme NAM |
| `PUT /api/v1/intervention/parametres-notes` | E1 | 500 ms | à mesurer (plan `vm13`) — une ligne par tenant |
| `GET /api/v1/intervention/interventions/{id}/notes` | L1 | 150 ms | à mesurer (plan `vm13`) — notes d'une intervention (≤ 20), résumé de chacune |
| `POST /api/v1/intervention/interventions/{id}/notes` | E1 | 500 ms | à mesurer (plan `vm13`, groupe d'écriture) — rendu du modèle avec l'intervention habillée, version 1 et piste d'audit dans une transaction (VM-13, ADR 0054) |
| `GET /api/v1/intervention/notes/{id}` | L1 | 150 ms | à mesurer (plan `vm13`) — note, versions (≤ 50) et signatures, auteurs nommés, ETag |
| `PUT /api/v1/intervention/notes/{id}` | E1 | 500 ms | à mesurer (plan `vm13`, groupe d'écriture) — version ajoutée sur la version lue (If-Match) |
| `POST /api/v1/intervention/notes/{id}/signature` | E1 | 800 ms | à mesurer (plan `vm13`, compte local du jeu volume, VM-13b) — comprend la vérification Argon2id du mot de passe ressaisi (≈ 300 ms, ADR 0039) puis SHA-256 et Ed25519 (ADR 0054) ; sous la stratégie `VINASIGN` (VM-13e, ADR 0062), un aller-retour vers VinaSign s'y ajoute (jeton gardé, délai borné à 10 s, au-delà 503) : budget à mesurer contre le bac à sable de VinaSign |
| `GET /api/v1/intervention/notes/{id}/verification` | L1 | 150 ms | à mesurer (plan `vm13`) — empreinte recalculée sur la version signée et contrôle du sceau |
| `GET /api/v1/intervention/notes/{id}/pdf` | T1 | 2 s | à mesurer (plan `vm13`) — consignation de la divulgation, lecture de l'usager et de l'admission, rendu PDF/A-2b balisé avec trois Code 128 (VM-13) ; sous `ETABLISSEMENT` ou `VINASIGN`, cachet PAdES (VM-13d, VM-13e : aller-retour VinaSign borné à 10 s) |
| `GET /api/v1/microbiologie/antibiogrammes-cumules` | T1 | 2 s | requête relevée à 994 ms sur le volume (1 373 ms avec filtre d'unité, VM-14b) ; tir `vm14` à mesurer (fin de semaine) — antibiogramme cumulé d'une année du jeu volume : une requête agrégée (premier isolat, interprétation retenue, comptes), seuil et libellés en vigueur (VM-14, ADR 0046) |
| `GET /api/v1/microbiologie/antibiogrammes-cumules/export` | T1 | 2 s | à mesurer (plan `vm14`) — même calcul, fichier CSV ou XLSX portant période, périmètre, seuil et version des paramètres (VM-14, VM-14b) |
| `GET /api/v1/microbiologie/antibiogrammes-cumules/options` | L2 | 300 ms | à mesurer (plan `vm14`) — installations, unités, valeurs des catalogues désignés, antimicrobiens de l'antibiogramme (VM-14) |
| `GET /api/v1/microbiologie/parametres-cumul` | L1 | 150 ms | à mesurer (plan `vm14`) — paramètres en vigueur et ETag (VM-14) |
| `PUT /api/v1/microbiologie/parametres-cumul` | E1 | 500 ms | à mesurer (plan `vm14`) — nouvelle version en ajout seul, sur la version lue (VM-14) |
| `GET /api/v1/rapport/types` | L1 | 150 ms | à mesurer (plan `vm15`, fin de semaine) — catalogue des quatre types, filtres et regroupements (stratégies du code, VM-15) |
| `GET /api/v1/rapport/modeles` | L2 | 300 ms | à mesurer (plan `vm15`) — rapports préconfigurés du tenant (≤ 200), par code |
| `POST /api/v1/rapport/modeles` | E1 | 500 ms | à mesurer (plan `vm15`, groupe d'écriture) — critères validés par la source du type, borne de 200 sous verrou du tenant (ADR 0055) |
| `PUT /api/v1/rapport/modeles/{id}` | E1 | 500 ms | à mesurer (plan `vm15`) — écriture conditionnelle sur la version lue (If-Match) |
| `POST /api/v1/rapport/executions` | T1 | 5 s | à mesurer (plan `vm15`) — rapport ad hoc en temps réel (classe « rapport ad hoc ») : calcul de la source par son port publié, période ≤ 366 jours, ≤ 2 000 lignes (VM-15, ADR 0055) ; type `CORRELATION` mesuré par le plan `vm16` : ≤ 12 tranches × ≤ 10 niveaux × 2 calculs d'antibiogramme cumulé (VM-16, ADR 0056), plus, avec un filtre d'événements, un compte des toxines positives par niveau × tranche (≤ 10 000 événements et ≤ 10 000 présences, VM-16b, ADR 0059) |
| `GET /api/v1/rapport/modeles/{id}/execution` | T1 | 5 s | à mesurer (plan `vm15`) — rapport préconfiguré, période résolue au jour ; mêmes bornes que l'ad hoc |
| `GET /api/v1/rapport/filtres/{filtre}/valeurs` | L2 | 300 ms | à mesurer (plan `vm15`) — valeurs proposées à un filtre : référentiel du tenant lu par le port publié de la dimension (installations, unités, molécules, classes ATC, organismes, règles, types d'intervention), libellés par langue (VM-15b) |
| `GET /api/v1/rapport/modeles/{id}/export` | T1 | 5 s | à mesurer (plan `vm15`) — rapport préconfiguré exporté, période résolue par le serveur au jour de l'export ; mêmes bornes et formats que l'export ad hoc (VM-15b) |
| `POST /api/v1/rapport/exports` | T1 | 5 s | à mesurer (plan `vm15`) — même calcul rendu en CSV, XLSX ou PDF/A-2b balisé (EF-06) |
| `GET /api/v1/laboratoire/parametres` | L2 | 300 ms | à mesurer (fin de semaine) |
| `POST /api/v1/laboratoire/parametres` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/pharmacie/antimicrobiens` | L2 | 300 ms | à mesurer (fin de semaine) — référentiel paginé, état et DDD en vigueur calculés au jour (VM-01) |
| `POST /api/v1/pharmacie/antimicrobiens/{id}/ddd/annulation` | E1 | 500 ms | hors tir — reprise motivée d'une saisie erronée, écriture d'administration rare (quelques par an) : révision conditionnelle, entrée du journal, réparation d'une ligne, dans une transaction (VM-01-R, ADR 0057) |
| `POST /api/v1/pharmacie/antimicrobiens/{id}/ddd/correction` | E1 | 500 ms | hors tir — reprise motivée d'une saisie erronée, écriture d'administration rare (quelques par an) : révision conditionnelle, entrée du journal, réparation d'une ligne, dans une transaction (VM-01-R, ADR 0057) |
| `POST /api/v1/pharmacie/antimicrobiens/{id}/surveillance/retrait/annulation` | E1 | 500 ms | hors tir — reprise motivée d'une saisie erronée, écriture d'administration rare (quelques par an) : révision conditionnelle, entrée du journal, réparation d'une ligne, dans une transaction (VM-01-R, ADR 0057) |
| `GET /api/v1/pharmacie/antimicrobiens/{id}/reprises` | L2 | 300 ms | hors tir — journal des reprises d'un antimicrobien, page indexée (tenant, antimicrobien, instant) (VM-01-R) |
| `POST /api/v1/pharmacie/antimicrobiens` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/pharmacie/antimicrobiens/{id}` | L1 | 150 ms | à mesurer (fin de semaine) — un antimicrobien et sa version (`ETag`), relu après un conflit (ADR 0040) |
| `PUT /api/v1/pharmacie/antimicrobiens/{id}` | E1 | 500 ms | à mesurer (fin de semaine) — `If-Match` exigé (ADR 0040) |
| `POST /api/v1/pharmacie/antimicrobiens/{id}/ddd` | E1 | 500 ms | à mesurer (fin de semaine) — DDD datée par voie (EF-19) |
| `POST /api/v1/pharmacie/antimicrobiens/{id}/surveillance` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/pharmacie/antimicrobiens/{id}/surveillance/retrait` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/pharmacie/parametres` | L2 | 300 ms | à mesurer (fin de semaine) — désignations et valeurs proposées (référentiels bornés, ≤ 200) |
| `PUT /api/v1/pharmacie/parametres` | E1 | 500 ms | à mesurer (fin de semaine) — `If-Match` exigé (ADR 0040) |
| `GET /api/v1/patients/{id}/administrations` | L2 | 300 ms | à mesurer (fin de semaine) — antibiotiques administrés à un usager, paginés, état calculé (VM-04) |
| `POST /api/v1/integration/exceptions/{id}/rejeu` | E1 | 500 ms | à mesurer (fin de semaine) — rejeu d'un message en quarantaine, journalisé (VM-04) |
| `RAS^O17 → administration` | E1 | 500 ms | à mesurer (plan `vm04`) — dépôt `POST …/connecteurs/{code}/messages` d'une dose GespharX : traduction, ajout, accusé (VM-04) |
| `GET /api/v1/consommation/indicateurs` | T1 | 2 s | à mesurer (plan `vm07`, fin de semaine) — DDD, DOT, LOT pour 1 000 jours-présence calculés à la lecture (ADR 0047) : un mois du jeu volume, 60 000 administrations et 2 000 présences, au plus 200 000 de chaque (422 au-delà) (VM-07) |
| `GET /api/v1/consommation/dimensions` | L2 | 300 ms | à mesurer (plan `vm07`) — installations, unités, molécules, classes ATC et voies proposées aux filtres (référentiels bornés) (VM-07) |
| `GET /api/v1/consommation/conversions` | L2 | 300 ms | à mesurer (plan `vm07`) — conversions d'unités du tenant, paginées (VM-07) |
| `POST /api/v1/consommation/conversions` | E1 | 500 ms | à mesurer (plan `vm07`) — conversion en ajout seul, paire non orientée unique, journal de configuration (VM-07) |
| `GET /api/v1/patients/{id}/antibiotiques-infection` | L2 | 300 ms | à mesurer (fin de semaine) — antibiotiques d'un usager avant et pendant un épisode, au plus 365 + 365 jours et 5 000 administrations (VM-07, EF-26) |
| `GET /api/v1/audit/configuration` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/audit/configuration/versions` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/audit/configuration/verification` | T1 | 2 s | à mesurer (fin de semaine) — chaîne entière, par pages de 100 |
| `GET /api/v1/audit/saisies` | L2 | 300 ms | VF-34, 6 déc. 2026 : charge 50 util. (`vf34-charge`, 103 éch.) : p95 97 ms ✔ · charge 100 util. (`vf34-charge`, 208 éch.) : p95 100 ms ✔ · 10 util. (`vf31`, 217 éch.) : p95 87 ms ✔ — journal des saisies des sites de la portée, paginé, du plus récent au plus ancien ; rôles des auteurs en une lecture (VF-31, EF-62, ADR 0156) |
| `POST /api/v1/audit/configuration/exports` | T1 | 2 s | à mesurer (fin de semaine) — au plus 10 000 entrées |
| `GET /api/v1/configuration/session` | L1 | 150 ms | à mesurer (fin de semaine) — à chaque ouverture de l'application |
| `GET /api/v1/configuration/aides/{cle}` | L1 | 150 ms | à mesurer (fin de semaine) — un complément par écran |
| `GET /api/v1/configuration/aides` | L2 | 300 ms | à mesurer (fin de semaine) — au plus 200 compléments |
| `POST /api/v1/configuration/aides/{cle}` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/configuration/aides/{cle}/retrait` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/configuration/tableau-de-bord` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/configuration/tableau-de-bord` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/configuration/tableau-de-bord/profils` | E1 | 500 ms | à mesurer (fin de semaine, `vf52`) — ≤ 20 profils et ≤ 50 rôles par profil (VF-52, ADR 0180) |
| `PUT /api/v1/configuration/tableau-de-bord/profils/{id}` | E1 | 500 ms | à mesurer (fin de semaine, `vf52`) — verrou de ligne du profil, rôles réécrits (≤ 50) |
| `POST /api/v1/configuration/tableau-de-bord/profils/{id}/retrait` | E1 | 500 ms | à mesurer (fin de semaine, `vf52`) |
| `GET /api/v1/configuration/formulaires` | L2 | 300 ms | à mesurer (fin de semaine) |
| `POST /api/v1/configuration/formulaires` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/configuration/formulaires/{id}/brouillon` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/configuration/formulaires/{id}/publication` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/notifications` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/notifications/destinataires` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/notifications/destinataires` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/retention/politique` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/retention/politique` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/retention/purges` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/retention/dispositions` | L2 | 300 ms | à mesurer (fin de semaine) — page de demandes |
| `POST /api/v1/retention/dispositions` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/retention/dispositions/{id}/approbation` | T1 | 2 s | à mesurer (fin de semaine) — au plus 20 lots de 1 000 archives |
| `GET /api/v1/retention/archives` | L2 | 300 ms | à mesurer (fin de semaine) — page sans contenu |
| `GET /api/v1/retention/archives/{id}` | L2 | 300 ms | à mesurer (fin de semaine) |
| `POST /api/v1/portabilite/exports` | X1 | premier octet 2 s ; débit à mesurer | à mesurer (fin de semaine) |
| `GET /api/v1/portabilite/exports` | L2 | 300 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/locataires/{id}/destruction` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/locataires/{id}/destruction/approbation` | X1 | transaction proportionnelle au volume du tenant | à mesurer hors heures |
| `GET /api/v1/plateforme/locataires/{id}/destruction` | L1 | 150 ms | à mesurer (fin de semaine) |
| `GET /api/v1/audit/consultations` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/audit/isolement` | L2 | 300 ms | à mesurer (fin de semaine) |
| `POST /api/v1/audit/preuves` | T1 | 5 s | à mesurer (fin de semaine) |
| `GET /api/v1/securite/seuils` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/securite/seuils` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/securite/evenements` | L2 | 300 ms | à mesurer (fin de semaine) |
| `GET /api/v1/securite/evenements/{id}` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/securite/evenements/{id}/rubriques` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/securite/evenements/{id}/cloture` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/plateforme/locataires/{id}/modules` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/locataires/{id}/modules` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/plateforme/locataires/{id}/fournisseur-identite` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/locataires/{id}/fournisseur-identite` | E1 | 500 ms | VF-34, 6 déc. 2026 : 10 util. (`vf26`, 1 éch.) : p95 55 ms ✔ |
| `GET /api/v1/plateforme/offres` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/offres` · `POST /api/v1/plateforme/offres/{id}` | E1 | 500 ms | à mesurer (fin de semaine) |
| `GET /api/v1/plateforme/modules` | L1 | 150 ms | à mesurer (fin de semaine) |
| `GET /api/v1/plateforme/locataires/{id}/abonnement` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/locataires/{id}/abonnement` | E1 | 500 ms | à mesurer (fin de semaine) |
| `POST /api/v1/acces/utilisateurs` (plafond de licences contrôlé) | E1 | 500 ms | à mesurer (MT-10 b : deux lectures de plus) |
| `GET /api/v1/plateforme/taxes` | L1 | 150 ms | à mesurer (fin de semaine) |
| `GET /api/v1/plateforme/prefactures` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/plateforme/taxes` · `POST /api/v1/plateforme/taxes/{id}` · `POST /api/v1/plateforme/offres/{id}/tarif` | E1 | 500 ms | à mesurer |
| `POST /api/v1/plateforme/prefactures/{id}/validation` | E1 | 500 ms | à mesurer |
| `POST /api/v1/plateforme/prefactures/calcul` | Traitement | 30 s pour 200 tenants | à mesurer (MT-10 c : une lecture d'accès, d'offre et de licences par tenant) |
| `GET /api/v1/plateforme/prefactures/export` | Export | 5 s | à mesurer |
| `GET /api/v1/integration/lots` | L1 | 150 ms | à mesurer (fin de semaine) |
| `POST /api/v1/integration/connecteurs/{code}/lots` | Traitement | 5 000 messages en 10 min | à mesurer avec les volumes de Q-05 (ADR 0023) |
| `GET /api/v1/developpement/profils` | L1 | 150 ms | profil local seulement (ADR 0018) : hors engagement de service |
| `POST /api/v1/developpement/sessions` | E1 | 500 ms | profil local seulement (ADR 0018) : hors engagement de service |

### Mesures du socle, 10 novembre 2026 (plan `st13`, jeu « volume » : 400 000 patients, 3 tenants)

- **Correctif trouvé par le tir** : la recherche de patients durait 22 s au p95. En plan générique (requête préparée), les filtres
  optionnels « `:x IS NULL OR …` » empêchaient tout usage d'index (16 s, `EXPLAIN ANALYZE`). Filtres assemblés selon les critères
  présents et préfixe en bornes `~>=~`/`~<~` servies par l'index `text_pattern_ops`, ordre fourni par l'index : 0,3 ms (page),
  5,5 ms (total).
- **Démasquage reclassé de L1 en E1** : l'opération écrit de façon synchrone au journal de consultation avant de répondre
  (traçabilité des consultations) ; ce n'est pas une lecture. Mesuré à 265 ms au p95 à 1 utilisateur. Piste : une seule transaction pour la lecture,
  la vérification du type et la consignation (trois aujourd'hui).
- **Profil nominal (10 utilisateurs, 120 s) non concluant** : le poste de mesure était saturé (charge moyenne 370 à 450, dont
  l'indexation Java de l'IDE à 500 % de CPU) ; même la lecture triviale du référentiel dépassait 500 ms. Le verdict nominal
  doit être refait sur un poste ou un environnement dédié avant d'être présenté au client. Aucune erreur 5xx, aucune assertion
  en échec sur 6 000 requêtes.
- Rapports : `perf/rapports/` (verdict, tableau de bord JMeter, résultats bruts).

### Mesures de VF-34b, 6 décembre 2026 (correction des lectures composées de `pilotage`)

Tir court `vf34-charge` à 50 utilisateurs (120 s de montée + 300 s) après l'[ADR 0163](../adr/0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md)
(une lecture par source pour tous les sites, une transaction en lecture seule par lecture composée) : les quatre lectures
composées tiennent leur budget T1 (alertes 577 ms, anomalies 640 ms, tableau de bord 1 179 ms, rapport de coûts 1 303 ms au p95),
0 erreur. La cible globale des lectures (p95 < 300 ms) reste non tenue (483 ms ; 222 ms hors `pilotage`). Les exports et
l'évolution du rapport, non joués par ce plan, gardent leur mesure de VF-34 jusqu'au tir de recette. Détail :
[rapport ENF-12, §9](rapport-tir-charge-enf12.md#9-correction-vf-34b).

### Mesures de VF-34, 6 décembre 2026 (tir composite ENF-12 et plans des stories, jeu « volume » des services alimentaires)

Les statuts « VF-34 » du tableau ci-dessus viennent de trois sources : le tir composite `vf34-charge` à 50 puis 100 utilisateurs
(120 s de montée + 600 s, réflexion de 3 à 7 s) et le tir court de chaque plan de story (10 utilisateurs, 120 s, sans réflexion).
Synthèse, diagnostic et pistes : [rapport du tir de charge ENF-12](rapport-tir-charge-enf12.md).

- **Tenus** : toutes les écritures, et toutes les lectures hors des lectures composées de `pilotage`. Aucune erreur 5xx.
- **Hors budget** : `GET /api/v1/pilotage/alertes`, `…/anomalies`, `…/tableau-de-bord`, `…/rapports/couts` et ses exports
  (T1) — cause structurelle mesurée (une transaction par port, par source et par site : 3 954 instructions SQL pour une page
  d'alertes), pistes au rapport §5, corrigée par VF-34b (ci-dessus) ; `GET /api/v1/menu/cycles/{id}/recommandations` (L3, 1,5 s) ; chargement d'une liste de
  5 000 lignes rejetée et ajout d'une photo de 3,8 Mio (T1, ≈ 2,3 à 2,5 s, calcul de masse à rendre asynchrone).
- **Non concluants** (assertion du plan, pas de la performance) : `vf05b-nutrition` (le jeu « volume » ne désigne aucun catalogue
  d'unités), `vf20` (scénarios du jeu sur un mets inconnu), `vf26` (quota SCIM du tenant non relevé pour le tir : 429),
  `vf28` (avis non signé : 401 rendu, autre code attendu), `vf31` (paramètres des anomalies : 403 pour l'utilisateur de mesure).
- Poste de mesure partagé avec d'autres chantiers (charge de 20 à 220 sur 12 cœurs selon le moment) : les temps sont pessimistes
  et le tir de recette se refera sur la préproduction.

## 4. Projet de performance

Projet séparé [`perf/`](../../perf/README.md) : plans JMeter par lot d'opérations, données CSV, `verifier-slo` qui lit ce document.

### 4.1 Volumétrie de référence

Jeu « volume » (contexte Liquibase `volume`, profil `perf`) : trois tenants qui partagent les tables (le tenant mesuré et deux
voisins), pour mesurer avec la RLS et des index réellement partagés.

| Domaine | Par tenant | Ordre de grandeur visé (premier client) | Lot JMeter |
|---|---|---|---|
| Patients | ≈ 133 000 (400 000 au total) | population desservie | `st13` |
| Structure (VF-01a) | 4 régions, 22 sites (capacité de 60 à 270 couverts) et 20 lieux de stockage par site (`organisation volume-001`, `volume-003`) | camps et cafétérias d'un donneur d'ordre | `mt03` |
| Contingents et cédules (VF-07a) | 88 contingents (4 par site), 176 cédules (14-7 puis 21-7) (`prevision volume-002`) ; plafonds de 200 et 1 000 | équipes d'un chantier ou d'un camp en rotation | `vf07` |
| Présences réelles, facteurs, paramètres de prévision (VF-16) | 5 940 présences réelles (22 sites × 3 repas × 90 jours), 44 facteurs, 1 jeu de paramètres (`prevision volume-003`), types désignés (`referentiel volume-vf16-types-prevision`) ; plafond de 1 000 facteurs | un camp nourri trois fois par jour, fenêtre d'historique la plus large pleine | `vf16` |
| Popularité relative (VF-17) | 1 jeu de paramètres de popularité par tenant de volume (`prevision volume-004`) ; portions servies de la production (VF-13) ; plafonds de 25 000 portions lues, 1 000 mets, 500 repas par cycle | un camp dont on lit un an de services pour prévoir la part de chaque choix | `vf17` |
| Quantités recommandées (VF-18) | 1 jeu de paramètres de quantités par tenant de volume (`prevision volume-005`) ; présences réelles (VF-16), portions servies et surplus de la production (VF-13), menus approuvés (VF-08) ; plafonds de 30 mets par demande et 100 mets lus aux surplus | un camp dont on recommande les portions de chaque mets du souper | `vf18` |
| Listes de prix (VF-03) | 52 listes appliquées (une par semaine de 2026) des fournisseurs P4 à P8 du jeu catalogue, ≈ 80 lignes et autant de prix chacune (≈ 4 200 prix) (`tarification volume-001`) ; plafonds de 5 000 lignes par liste, 200 sites et 500 prix convenus par contrat | un fournisseur par famille, une liste par semaine | `vf03-prix-contrats` |
| Cycles de menus (VF-07b) | 88 cycles de 21 jours (4 par site), 176 journées d'exception (`menu volume-002`) | un cycle par période et par site | `vf07` |
| Menus, règles et classements (VF-08) | 5 544 repas (`menu.repas_cycle` : 88 cycles × 21 jours × 3 types de repas, 2 mets chacun), 1 500 classements de mets (`menu.classement_mets`, 1 ou 2 des 12 familles fictives), 5 règles actives en avertissement, une par stratégie (`menu.regle_composition`) (`menu volume-003`) ; `menu.modification_menu` vide au chargement, alimentée par le plan ; plafonds de 30 règles par tenant et de 120 jours par cycle ; mets du cycle lus dans le bottin par identifiants (lots de 500 sous `in`, ADR 0121) | un menu de 3 semaines par site, 60 à 150 mets distincts par cycle | `vf08-menus` |
| Recettes et gabarits (VF-04, VF-05) | 1 500 recettes actives de 8 ingrédients et 5 étapes, une sur dix avec un brouillon (`recette volume-001`) ; 300 gabarits actifs dont la ligne 1 déclare 3 substituts de la même catégorie (`recette volume-003`, 900 substituts) ; plafonds de 60 ingrédients, 10 substituts par ingrédient et 99 versions par recette | bottin d'un donneur d'ordre : quelques centaines à 2 000 mets, un sur cinq servi en variantes | `vf04-recettes` |
| Catalogues `pathogene` / correspondances SIL-P | 300 valeurs / 5 000 correspondances | table de codes d'un laboratoire | `mt04` |
| Antimicrobiens (VM-01) | 400 molécules, 3 DDD datées chacune (2 voies, une révision), 1 sur 4 sous surveillance (période close + période en cours) | formulaire d'un établissement : 150 à 300 molécules, révisions OMS annuelles | `vm01` |
| Voies et unités (VM-01) | catalogues désignés de 4 voies et 4 unités | catalogues du tenant | `vm01` |
| Administrations (VM-04) | 2 000 usagers × 30 doses sur 10 jours (60 000 lignes, dont 2 % annulées et 2 % remplacées) ; correspondances GESPHARX de 400 médicaments, 4 voies, 4 unités | 3 sites, ≈ 300 lits : 1 000 à 2 000 doses d'antibiotiques par jour | `vm04` |

La liste paginée des antimicrobiens lit quatre requêtes par page quel que soit le volume (total, page, DDD et périodes de la page,
plans dans la [fiche VM-01](../stories/VM-01.md#7-plans-dexécution-explain)) ; le port publié répond par une requête indexée.
Les administrations d'un usager se lisent en deux requêtes par page (total, page) par l'index
`(locataire_id, patient_id, administree_le DESC, id DESC)` ; l'état de chaque ligne par l'index unique de clôture (VM-04).
| Antibiogrammes (VM-05) | jeu Liquibase `microbiologie volume-001` : 5 000 cultures positives sur un an (une sur quatre à deux isolats, ≈ 6 250 antibiogrammes), versions préliminaire puis finale, 20 lignes chacune (≈ 250 000 lignes) ; le plan y ajoute ses ORU^R01 à 20 antibiotiques distincts | ≈ 15 000 cultures positives par an, 3 à 4 versions chacune ; 20 lignes par isolat | `vm05` |
| Règles et alertes (VM-10) | jeu Liquibase `decision volume-001` : échelle de 4 priorités, 20 règles approuvées, 20 000 alertes sur 10 000 usagers réparties sur les cinq états, une ligne d'historique chacune | ≈ 50 règles ; 50 à 200 alertes ouvertes par jour pour ≈ 300 lits | `vm10` |
| Antibioprophylaxie (VM-11) | jeu Liquibase `decision volume-vm11-001` : 3 types de chirurgie désignés, 400 cas chirurgicaux sur les 400 premiers usagers, incisions réparties sur les 30 jours précédant le chargement ; les administrations de `pharmacie volume-002` forment le contexte | ≈ 300 à 500 chirurgies par mois pour un CAMP régional | `vm11` |
| Interventions (VM-12) | jeu Liquibase `intervention volume-vm12-001` : catalogues désignés, 10 000 interventions sur 10 000 usagers, deux entrées chacune (consignation, suivi), un tiers en attente | ≈ 20 à 60 interventions par jour pour ≈ 300 lits | `vm12` |
| Antibiogrammes cumulés (VM-14) | même jeu `microbiologie volume-001` lu sur une année (2025-11-01 → 2026-10-31) : ≈ 5 000 premiers isolats (3 organismes × usager), 20 molécules ; paramètres du tenant en ajout seul, aucune donnée supplémentaire | antibiogramme annuel d'un CAMP : ≈ 15 000 cultures positives, 30 à 60 molécules testées | `vm14` |
| Consommation (VM-07) | aucune table de volume propre (indicateurs calculés à la lecture, ADR 0047) : les 60 000 administrations de VM-04 et 2 000 séjours (jeu Liquibase `parcours volume-001` : admission le 2026-09-28 dans une unité des 22 installations de mesure, un sur trois transféré le 2026-10-05, un sur deux sorti le 2026-10-20) ; 3 conversions d'unités (`consommation volume-001`) | 3 sites, ≈ 300 lits : ≈ 9 000 jours-présence et 30 000 à 60 000 doses par mois | `vm07` |
| Ligne du temps (VM-08) | aucune donnée propre (composition à la lecture, ADR 0049) : administrations de `pharmacie volume-002` (2 000 usagers, 10 jours), cultures de `microbiologie volume-001` ; mesures suivies : aucun jeu `volume` (reste à faire : les résultats du jeu n'ont pas de mesures) | par usager hospitalisé : 1 à 3 antibiotiques, 2 à 6 cultures et 20 à 60 mesures sur 14 jours ; fenêtre ≤ 92 jours | `vm08` |
| Listes de travail (VM-09) | jeu Liquibase `suivi volume-vm09-listes` : une liste de l'unité U-01 de l'installation de mesure 1 par tenant de mesure ; ses membres sont les séjours en cours du jeu `parcours volume-001` dans cette unité, les alertes celles de `decision volume-001` | une unité de 20 à 60 lits ; 5 à 50 usagers ajoutés ou retirés par liste ; une page de 20 usagers | `vm09` |

La liste paginée des antimicrobiens lit quatre requêtes par page quel que soit le volume (total, page, DDD et périodes de la page,
plans dans la [fiche VM-01](../stories/VM-01.md#7-plans-dexécution-explain)) ; le port publié répond par une requête indexée.
Les antibiogrammes d'un usager se lisent en quatre requêtes par page (total des cultures, page des cultures par `antibiogramme_patient_ix`, versions et lignes
de la page par clé primaire) ; le port publié parcourt `version_antibiogramme_preleve_ix` ([fiche VM-05](../stories/VM-05.md), §8).
Les alertes se lisent en deux requêtes par page (total, page) par `alerte_liste_ix (locataire_id, priorite_rang, constate_le DESC, id)` ;
les alertes d'un usager par `alerte_patient_ix` ; le dépistage d'un usager lit au plus 20 pages d'administrations, ses antibiogrammes
et les règles du tenant (≤ 200), puis verrouille chaque clé usager × règle constatée ([fiche VM-10](../stories/VM-10.md), ADR 0048).
Les interventions se lisent en deux requêtes par page (total, page) par `intervention_liste_ix (locataire_id, consignee_le DESC, id)` (ou l'index de l'usager, du type, du résultat selon le filtre) ; une intervention en deux requêtes par clé primaire (ligne, entrées) ; l'habillage lit une fois les deux catalogues et chaque nom d'auteur ([fiche VM-12](../stories/VM-12.md)).
L'antibiogramme cumulé se calcule en une seule requête agrégée (versions courantes de la période par
`version_antibiogramme_preleve_ix`, premier isolat par `DISTINCT ON`, lignes des premiers isolats par clé primaire) : seuls des
compteurs remontent ([fiche VM-14](../stories/VM-14.md), §7, ADR 0046).

### 4.2 Pool de connexions et réception HL7 (VM-04b)

La réception MLLP est retirée ([ADR 0164](../adr/0164-retrait-du-recepteur-mllp-herite-reduction-de-la-surface-d-attaque.md)) :
les connexions que le calcul ci-dessous lui réserve reviennent au trafic HTTP ; le dimensionnement reste à recaler au prochain tir.

| Paramètre | Valeur par défaut | Variable | Raison |
|---|---|---|---|
| `spring.datasource.hikari.maximum-pool-size` | 20 | `VINAFOOD_DB_POOL_MAXIMUM` | Chaque message HL7 tient une connexion le temps de son unité de travail ; la réception MLLP traite chaque connexion dans un fil virtuel (ADR 0030) : le nombre de fils n'est pas une borne, le pool l'est. 20 couvre 4 écouteurs × 4 connexions MLLP (16) et le trafic HTTP courant. |
| `spring.datasource.hikari.minimum-idle` | 5 | `VINAFOOD_DB_POOL_MINIMUM` | Connexions prêtes pour les rafales de messages. |
| `spring.datasource.hikari.connection-timeout` | 10 000 ms | `VINAFOOD_DB_POOL_ATTENTE_MS` | Au-delà, la requête échoue au lieu d'attendre indéfiniment. |
| `vinafood.integration.reception.attente-verrou-maximale` | 2 s (100 ms à 30 s) | `VINAFOOD_RECEPTION_ATTENTE_VERROU` | `lock_timeout` de la réservation MSH-10 : un doublon concurrent qui attend plus longtemps reçoit un refus temporaire (503 + `Retry-After`, ACK AR) que la source rejoue ; il ne retient jamais une connexion plus de 2 s. |

Dimensionnement : connexions nécessaires ≈ messages par seconde × durée d'une unité de travail (p95 de `RAS^O17 → administration`)
+ trafic HTTP ; à revoir au tir `vm04` (en fin de semaine) et si le nombre d'écouteurs MLLP augmente. Le nombre d'écouteurs MLLP
n'est pas borné par le code (`vinafood.integration.mllp.ecouteurs` en accepte autant que de ports distincts) : chaque écouteur
ajouté exige de revoir ce dimensionnement. Le hachage Argon2 de la connexion locale ne retient aucune connexion : la
vérification du mot de passe se fait hors transaction, seule la consignation de l'issue en ouvre une (ADR 0039).

Dépistage (VM-10, ADR 0048) : la réception d'une administration ou d'un antibiogramme ne tient **qu'une** connexion — l'usager
est inscrit à la boîte du dépistage dans sa transaction (deux écritures indexées), sans évaluation ni transaction propre ; le
budget ci-dessus est donc inchangé par VM-10. La consommation de la boîte tourne sur deux fils dédiés (`decision-`), un usager
par transaction : elle occupe **au plus une** connexion à la fois par instance (le passage quotidien, sur le second fil, une
connexion le temps de deux `INSERT … SELECT` par tenant). Total par instance : 16 (MLLP) + 1 (dépistage) + 1 (passage, la nuit)
≤ 20, le reste au trafic HTTP. La profondeur de la boîte (`vinafood.decision.boite.profondeur`) et les dépistages en échec
(`vinafood.decision.depistage.echecs`, `.signales`) se surveillent avec le pool : une profondeur qui croît signale une
consommation trop lente pour le débit reçu (augmenter `vinafood.decision.boite.lot` ou réduire l'intervalle, sans dépasser une
connexion par fil).

Lectures composées de VM-07 (consommation, ADR 0047) et VM-08 (ligne du temps, ADR 0049, 0050) : chaque requête HTTP lit ses
ports publiés **l'un après l'autre**, chacun dans sa transaction en lecture seule — une connexion à la fois par requête, tenue au
plus le temps d'une lecture bornée (T1, 2 s). Elles relèvent donc de la part HTTP du budget. Au pire cumul par instance —
16 connexions MLLP occupées, 1 dépistage, 1 passage quotidien —, il reste **2** connexions au trafic HTTP : une rafale de
tableaux de consommation ou de lignes du temps attendrait alors jusqu'à `connection-timeout` (10 s). Ce cumul n'est pas le
régime normal (le passage quotidien tourne la nuit, la réception MLLP plafonne rarement), mais un établissement qui sature ses
écouteurs MLLP pendant les heures de consultation porte `VINAFOOD_DB_POOL_MAXIMUM` à 24 (4 connexions HTTP garanties), dans la
limite de `max_connections` de PostgreSQL divisée par le nombre d'instances. À confirmer aux tirs `vm07`, `vm08` et `vm10`
joués ensemble (en fin de semaine).

## 5. SLI par tenant

Les requêtes HTTP sont mesurées par Micrometer (`http.server.requests`) avec l'étiquette `locataire` (identifiant du tenant, `plateforme`
pour la console, `aucun` avant authentification) et le gabarit de route (`uri`). Les seaux d'histogramme suivent les classes de SLO
(150 ms, 300 ms, 500 ms, 1 s, 2 s, 5 s). Le collecteur de l'exploitation lit `/actuator/prometheus` avec un jeton de plateforme muni de
`plateforme.sli.lire` ; toute autre demande est refusée.

| SLI | Requête PromQL (fenêtre de 5 min, par tenant) |
|---|---|
| Latence p95 | `histogram_quantile(0.95, sum by (le, locataire) (rate(http_server_requests_seconds_bucket{uri!~"/actuator.*"}[5m])))` |
| Part sous le SLO L2 (300 ms) | `sum by (locataire) (rate(http_server_requests_seconds_bucket{le="0.3"}[5m])) / sum by (locataire) (rate(http_server_requests_seconds_count[5m]))` |
| Disponibilité (hors 5xx) | `1 - sum by (locataire) (rate(http_server_requests_seconds_count{status=~"5.."}[5m])) / sum by (locataire) (rate(http_server_requests_seconds_count[5m]))` |
| Volume | `sum by (locataire) (rate(http_server_requests_seconds_count[5m]))` |

Un tenant est **dégradé** si sa disponibilité passe sous 99,9 % sur la plage 7 h – 19 h, ou si son p95 dépasse le SLO de la classe de
l'opération (tableau §3) ; l'alerte et le tableau de bord relèvent de l'exploitation (outil de supervision du fournisseur).
