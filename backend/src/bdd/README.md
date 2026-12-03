# Scénarios BDD des exigences du client

Ce répertoire, au même niveau que `src/main` et `src/test`, contient les **scénarios d'acceptation** de l'appel d'offres
**SQCN-SRI-2026-5126-01** (Santé Québec — CISSS de la Côte-Nord, antibiogouvernance), écrits en français dans la langue du client et
exécutés à chaque construction sur l'API réelle. Chaque scénario nomme l'exigence qu'il prouve : `EF-xx` (fonctionnelle) ou
`ENF-xx` (non fonctionnelle) du [dossier d'analyse](../../../docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/01_exigences_fonctionnelles.md),
rattachée aux critères `DV-x.y` du devis par la [matrice de traçabilité](../../../docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/05_matrice_tracabilite.md).

```
src/bdd/
├── scenarios/      un fichier Markdown par fonctionnalité : exigences couvertes, préparation, intention, blocs ```gherkin exécutables
├── resources/
│   └── donnees/    jeux de données JSON : profils, requêtes, corps, messages (aucune valeur métier dans le code des étapes)
└── java/ca/vinaitsolution/vinafoodservice/bdd/
    ├── ScenariosBddTest.java   suite JUnit Platform qui lance Cucumber
    ├── socle/                  extraction Markdown → Gherkin, contexte Spring, état du scénario, API, profils, jeux de données,
    │                           annuaire de l'organisme (doublure), messages de référence
    └── etapes/                 définitions d'étapes : communes, requêtes décrites en JSON, et une classe par domaine
```

## Principe

1. **Le Markdown est la source.** Chaque `scenarios/NN-domaine.md` décrit la fonctionnalité pour un lecteur métier (exigences
   couvertes, préparation, intention) ; seuls ses blocs ```gherkin sont exécutés. Le parseur Gherkin de Cucumber-JVM ne lisant pas
   le Markdown, une extraction a lieu à l'ouverture de la session de test (`socle/ExtractionAvantDecouverte`, écouteur JUnit
   Platform) : les blocs sont concaténés dans `target/bdd/fonctionnalites/NN-domaine.feature`, jamais modifié à la main.
2. **L'API réelle.** Le contexte Spring est celui des tests d'intégration (`IntegrationPostgres`) : PostgreSQL 17 réel par
   Testcontainers, rôle applicatif soumis à la RLS, chaîne de sécurité complète. Les étapes appellent l'API comme un client. Seuls
   les systèmes externes sont remplacés : l'Active Directory de l'organisme par sa doublure (`socle/AnnuaireDeLOrganisme` ; le
   LDAPS réel est éprouvé par `AuthentificationAnnuaireLdapsTest`), et les émetteurs HL7 (GespharX, Softmic, eClinibase) par les
   messages qu'ils déposent sur le connecteur, comme le moteur d'interface.
3. **Un tenant neuf par scénario** (`socle/Monde`) : aucun scénario ne dépend d'un autre ni des données d'un autre.
4. **Des profils réels** (`donnees/profils.json`) : pharmacienne d'antibiogouvernance, pilote, administratrices de la pharmacie,
   des interfaces et du laboratoire, approbatrice des règles, moteur d'interface… Chaque profil reçoit un rôle du tenant portant
   exactement ses permissions ; elles sont résolues côté serveur à chaque requête (ADR 0007). « Sans jeton », « sans rôle » et
   « opératrice de la plateforme » (console de l'éditeur, ADR 0011) sont des profils réservés.
5. **Des données en JSON.** Codes, catalogues, corps, messages HL7 : tout vient de `donnees/*.json`, validé à l'usage (un chemin
   absent nomme le jeu et le chemin).
6. **Préparer par l'API d'abord.** Une donnée se prépare par la route qui la crée en production (configuration du tenant,
   catalogues, correspondances, messages HL7). Une donnée qu'aucune route publique ne crée — un compte posé par l'annuaire, une
   administration déjà reçue, un jeu de référence calculé à la main (consommation, antibiogramme cumulé) — est posée par le dépôt
   du module ou par le script partagé avec l'essai d'intégration de la story, et l'étape le dit dans sa documentation.

## Requêtes décrites en JSON

La plupart des préparations et des actions n'exigent aucune étape Java : `EtapesRequetes` joue les requêtes nommées d'un jeu.

```gherkin
Étant donné « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
Quand « lectrice pharmacie » effectue « la lecture de PIP-TAZO » du jeu « antimicrobiens »
Quand « lectrice pharmacie » d'un autre tenant effectue « la lecture de PIP-TAZO » du jeu « antimicrobiens »
Alors la réponse a le statut 200
Et l'en-tête « ETag » vaut « "0" »
Et l'erreur nomme le champ « effetDu » avec le code « pharmacie.date-effet.passee »
```

Une requête du jeu (`/requetes/<nom>`) porte `methode`, `chemin`, et au plus un corps : `corps` (JSON), `segments` (message HL7,
segments joints par CR) ou `fichier` (message de référence du chemin de classes, ex. `/hl7/softmic/01-culture-preliminaire.hl7`) ;
`entetes` (`If-Match`…) ; `retenir` — un nom, qui retient `$.id` de la réponse, ou `{"nom", "chemin"}` pour un autre chemin JSON.
Une entrée peut être une **liste** de requêtes, jouées dans l'ordre (une configuration en plusieurs appels). Les gabarits sont
remplis à l'envoi : `${nom}` (identifiant retenu), `${locataire}` (tenant du scénario), `${aujourdhui}`, `${aujourdhui+N}`,
`${aujourdhui-N}` (jour civil de la plateforme, `America/Toronto`). « a effectué » exige une réponse 2xx ; « effectue » retient la
réponse pour les vérifications qui suivent.

## Écrire un scénario

- En français, avec `# language: fr` en tête du premier bloc ; mots-clés `Fonctionnalité`, `Contexte`, `Scénario`,
  `Plan du Scénario`, `Exemples`, `Étant donné`, `Quand`, `Alors`, `Et`, `Mais`.
- Les valeurs passées aux étapes sont entre guillemets français : `« SARM »`.
- Un `Plan du Scénario` ne liste que des **clés** du jeu de données (ex. le nom d'une requête) ; les valeurs vivent dans le JSON.
- Un scénario vérifie un comportement ; son titre commence par l'exigence qu'il prouve (`EF-24 — …`). Chaque critère EF d'une
  story a au moins un scénario, **refus compris** (permission absente, autre tenant, saisie invalide nommant le champ).
- Toute nouvelle fonctionnalité est ajoutée au tableau ci-dessous et nommée dans la fiche de sa story (`docs/stories/VM-xx.md`).

## Exécuter

```bash
./mvnw test -Dtest=ScenariosBddTest -Dsurefire.failIfNoSpecifiedTests=false   # scénarios BDD seuls
./mvnw verify                                                                 # avec toutes les portes
```

Rapports : `target/bdd/rapport.html` (lisible) et `target/bdd/rapport.json`.

## Fonctionnalités

| Fichier | Domaine | Exigences | Story |
|---|---|---|---|
| [00-socle](scenarios/00-socle.md) | Chaîne BDD, profils, tenant de référence | EF-31 (refus par défaut) | socle |
| [04-parcours-patients](scenarios/04-parcours-patients.md) | Fiche, identifiants chiffrés et masqués, recherche, parcours, réadmissions | EF-17, EF-21, EF-22, EF-34 ; ENF-07, ENF-08 | socle |
| [07-droits-securite](scenarios/07-droits-securite.md) | Droits, révocation, journaux, accès anormaux, conservation, portabilité | EF-31, EF-34 ; ENF-21 | socle |
| [08-configuration-multitenant](scenarios/08-configuration-multitenant.md) | Isolation des organismes, console de l'éditeur, correspondances, tableau de bord, aide | EF-02, EF-21, EF-31 ; ENF-26 | socle |
| [09-interventions](scenarios/09-interventions.md) | Interventions typées, suivi daté, historique, alerte traitée | EF-13, EF-11, EF-03, EF-34 | VM-12 |
| [09-listes-de-travail](scenarios/09-listes-de-travail.md) | Listes de travail, annotation, export, transfert du suivi | EF-09, EF-17, EF-03 | VM-09 |
| [10-notes-evolutives](scenarios/10-notes-evolutives.md) | Notes évolutives par modèles, signature scellée, PDF/A | EF-14, EF-15, EF-16, EF-03, EF-34 | VM-13 |
| [11-antibioprophylaxie](scenarios/11-antibioprophylaxie.md) | Antibioprophylaxie chirurgicale : choix, moment, durée, conformité | EF-28, EF-10, EF-23, EF-03 | VM-11 |
| [12-rapports](scenarios/12-rapports.md) | Rapports préconfigurés et ad hoc, filtres combinés, exports ; corrélations | EF-04 à EF-07, EF-27, EF-03 | VM-15, VM-16 |
| [13-referentiel-antimicrobiens](scenarios/13-referentiel-antimicrobiens.md) | Molécules, abréviation locale, DDD datées, sélection sous surveillance | EF-02, EF-19, EF-24 | VM-01 |
| [14-authentification](scenarios/14-authentification.md) | Connexion locale ou par l'annuaire, mot de passe, révocation par groupe, second facteur | EF-30 à EF-33 | VM-02, VM-02b, VM-06 |
| [15-edition-concurrente](scenarios/15-edition-concurrente.md) | Lecture libre, version lue, seconde écriture refusée nommant l'auteur | EF-03 | VM-03 |
| [16-administrations-gespharx](scenarios/16-administrations-gespharx.md) | RAS de GespharX au jour près, correspondances, quarantaine, rejeu, annulation | EF-21, EF-22, EF-25 | VM-04, VM-04b |
| [17-antibiogrammes](scenarios/17-antibiogrammes.md) | ORU de Softmic, versions préliminaire, finale, corrigée ; quarantaine et rejeu | EF-22, EF-18 | VM-05 |
| [18-antibiogrammes-cumules](scenarios/18-antibiogrammes-cumules.md) | Premier isolat, seuil minimal, filtres, exports, paramètres | EF-18, EF-03 | VM-14 |
| [19-consommation](scenarios/19-consommation.md) | DDD, DOT, LOT pour 1 000 jours-présence ; antibiotiques avant et pendant l'infection | EF-08, EF-26 | VM-07 |
| [20-ligne-du-temps](scenarios/20-ligne-du-temps.md) | Séjours, antibiotiques, cultures, analyses suivies ; consultation consignée | EF-12, EF-34 | VM-08 |
| [21-depistage](scenarios/21-depistage.md) | Règles versionnées approuvées par une autre personne, alertes, avertissements, actions | EF-10, EF-11, EF-23, EF-24, EF-29, EF-03 | VM-10 |
