# Scénarios BDD des exigences du client

Ce répertoire, au même niveau que `src/main` et `src/test`, contient les **scénarios d'acceptation** de VinaFoodService, écrits en
français dans la langue du client et exécutés à chaque construction sur l'API réelle. Chaque scénario nomme l'exigence qu'il prouve :
`EF-xx` (fonctionnelle) ou `ENF-xx` (non fonctionnelle), rattachée aux exigences du client par la matrice de traçabilité (document
d'analyse tenu hors du dépôt public).

```
src/bdd/
├── scenarios/      un fichier Markdown par fonctionnalité : exigences couvertes, préparation, intention, blocs ```gherkin exécutables
├── resources/
│   ├── donnees/    jeux de données JSON : profils, requêtes, corps (aucune valeur métier dans le code des étapes)
│   └── exigences/  identifiants des exigences, et liste de celles qu'aucun scénario ne prouve (motif et preuve)
└── java/ca/vinaitsolution/vinafoodservice/bdd/
    ├── ScenariosBddTest.java   suite JUnit Platform qui lance Cucumber
    ├── socle/                  extraction Markdown → Gherkin, contexte Spring, état du scénario, API, profils, jeux de données,
    │                           annuaire de l'organisme (doublure)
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
   LDAPS réel est éprouvé par `AuthentificationAnnuaireLdapsTest`). Les fournisseurs et SAP BTP (lot E) seront remplacés de même,
   par ce qu'ils déposent sur leur connecteur.
3. **Un tenant neuf par scénario** (`socle/Monde`) : aucun scénario ne dépend d'un autre ni des données d'un autre.
4. **Des profils réels** (`donnees/profils.json`) : gestionnaire de contrats, pilote du donneur d'ordre, administratrice et lectrice
   des référentiels… Les rôles alimentaires (chef cuisinier, magasinier, prestataire, fournisseur) s'ajoutent avec leurs stories. Chaque profil reçoit un rôle du tenant portant
   exactement ses permissions ; elles sont résolues côté serveur à chaque requête (ADR 0007). « Sans jeton », « sans rôle » et
   « opératrice de la plateforme » (console de l'éditeur, ADR 0011) sont des profils réservés.
5. **Des données en JSON.** Codes, catalogues, corps : tout vient de `donnees/*.json`, validé à l'usage (un chemin
   absent nomme le jeu et le chemin).
6. **Préparer par l'API d'abord.** Une donnée se prépare par la route qui la crée en production (configuration du tenant,
   catalogues, correspondances). Une donnée qu'aucune route publique ne crée — un compte posé par l'annuaire, un jeu de référence
   calculé à la main (coût de revient, prévision) — est posée par le dépôt
   du module ou par le script partagé avec l'essai d'intégration de la story, et l'étape le dit dans sa documentation.

## Requêtes décrites en JSON

La plupart des préparations et des actions n'exigent aucune étape Java : `EtapesRequetes` joue les requêtes nommées d'un jeu.

```gherkin
Étant donné « administratrice des référentiels » a effectué « l'ajout du catalogue des types de repas » du jeu « edition »
Quand « lectrice des référentiels » effectue « la lecture du catalogue » du jeu « edition »
Quand « lectrice des référentiels » d'un autre tenant effectue « la lecture du catalogue » du jeu « edition »
Alors la réponse a le statut 200
Et l'en-tête « ETag » vaut « "0" »
Et l'erreur nomme le champ « If-Match » avec le code « commun.validation.format-invalide »
```

Une requête du jeu (`/requetes/<nom>`) porte `methode`, `chemin`, et au plus un corps : `corps` (JSON) ;
`entetes` (`If-Match`…) ; `retenir` — un nom, qui retient `$.id` de la réponse, ou `{"nom", "chemin"}` pour un autre chemin JSON.
Une entrée peut être une **liste** de requêtes, jouées dans l'ordre (une configuration en plusieurs appels). Les gabarits sont
remplis à l'envoi : `${nom}` (identifiant retenu), `${locataire}` (tenant du scénario), `${aujourdhui}`, `${aujourdhui+N}`,
`${aujourdhui-N}` (jour civil de la plateforme, `America/Toronto`), `${semaine}` (sa semaine ISO, `AAAA-Www`). « a effectué » exige une réponse 2xx ; « effectue » retient la
réponse pour les vérifications qui suivent.

## Écrire un scénario

- En français, avec `# language: fr` en tête du premier bloc ; mots-clés `Fonctionnalité`, `Contexte`, `Scénario`,
  `Plan du Scénario`, `Exemples`, `Étant donné`, `Quand`, `Alors`, `Et`, `Mais`.
- Les valeurs passées aux étapes sont entre guillemets français : `« VOLAILLE »`.
- Un `Plan du Scénario` ne liste que des **clés** du jeu de données (ex. le nom d'une requête) ; les valeurs vivent dans le JSON.
- Un scénario vérifie un comportement ; son titre commence par l'exigence qu'il prouve (`EF-04 — …`). Chaque critère EF d'une
  story a au moins un scénario, **refus compris** (permission absente, autre tenant, saisie invalide nommant le champ).
- Toute nouvelle fonctionnalité est ajoutée au tableau ci-dessous et nommée dans la fiche de sa story (`docs/stories/VF-xx.md`).

## Porte des exigences

`CouvertureDesExigencesTest` (suite d'architecture, VF-62) échoue si une exigence `EF-01` à `EF-64` ou `ENF-01` à `ENF-35` :

- n'est nommée par le titre d'aucun scénario et n'a pas d'entrée dans [`exigences.json`](resources/exigences/exigences.json) ;
- n'est nommée que par des scénarios de refus (l'exigence est citée, jamais exercée) ;
- a une entrée qu'un scénario contredit, au motif trop court, ou dont une preuve n'existe pas dans le dépôt.

Une entrée `partielle` complète des scénarios : elle dit ce qu'ils ne prouvent pas. Une entrée entière remplace un scénario : on ne
simule pas un essai pour une propriété que l'exécution ne montre pas (attestation d'un auditeur, processus humain, propriété de
l'interface). Le texte des exigences reste hors du dépôt public : la liste n'en porte que les identifiants.

La porte lit les titres, pas l'intention : un titre qui nomme la mauvaise exigence passe. La relecture reste nécessaire.

## Exécuter

```bash
./mvnw test -Dtest=ScenariosBddTest -Dsurefire.failIfNoSpecifiedTests=false   # scénarios BDD seuls
./mvnw verify                                                                 # avec toutes les portes
```

Rapports : `target/bdd/rapport.html` (lisible) et `target/bdd/rapport.json`.

## Fonctionnalités

| Fichier | Domaine | Exigences | Story |
|---|---|---|---|
| [00-socle](scenarios/00-socle.md) | Chaîne BDD, profils, tenant de référence | ENF-11 (refus par défaut) | VF-00a |
| [07-droits-securite](scenarios/07-droits-securite.md) | Droits, révocation, journal intègre, conservation, portabilité | ENF-09, ENF-11, ENF-18, ENF-32 | VF-00a |
| [08-configuration-multitenant](scenarios/08-configuration-multitenant.md) | Isolation des donneurs d'ordre, console de l'éditeur, correspondances, aide | ENF-05, ENF-24, ENF-34, ENF-35 | VF-00a |
| [14-authentification](scenarios/14-authentification.md) | Connexion locale ou par l'annuaire, mot de passe, révocation par groupe, second facteur | ENF-08 à ENF-10 | VF-00a |
| [15-edition-concurrente](scenarios/15-edition-concurrente.md) | Lecture libre, version lue, seconde écriture refusée nommant l'auteur | ENF-05 | VF-00a |
| [16-gabarit-tenant](scenarios/16-gabarit-tenant.md) | Le tenant inscrit naît avec les 23 référentiels des services alimentaires ; isolation et refus | ENF-35, EF-61, ENF-24 | VF-00b |
| [17-structure-sites](scenarios/17-structure-sites.md) | Régions, sites implantés (fuseau, capacité), lieux de stockage typés ; isolement et refus | EF-61, ENF-35, ENF-24 | VF-01a |
| [18-partenaires](scenarios/18-partenaires.md) | Partenaires (prestataires, fournisseurs), affectations aux sites sans chevauchement, fin unique ; isolement et refus | EF-52, ENF-35, ENF-24 | VF-01b |
| [19-portee-organisation](scenarios/19-portee-organisation.md) | Portée d'organisation : un employé d'un prestataire ne voit que les sites desservis au jour, aucun pour un fournisseur ; détachement, refus, isolement | EF-52, ENF-11, ENF-24 | VF-01c |
| [20-contingents-cycles](scenarios/20-contingents-cycles.md) | Contingents et cédules, cycle de menus calé sur les cédules, journées d'exception, calendrier ; isolement et refus | EF-17, EF-19, ENF-24 | VF-07 |
| [21-catalogue-denrees](scenarios/21-catalogue-denrees.md) | Catalogue des denrées : fiche, catalogues désignés, allergènes, valeurs nutritives et valeurs quotidiennes, conversions, articles des fournisseurs, retrait ; édition concurrente, isolement et refus | EF-29, EF-30, ENF-05, ENF-24 | VF-02 |
| [22-modification-site](scenarios/22-modification-site.md) | Modification d'un site sur la version lue (409 nommant l'autrice, 428), site fermé figé, fermeture qui termine les affectations ouvertes ; isolement et refus | EF-61, ENF-05, ENF-24 | VF-01d |
| [24-prix-et-contrats](scenarios/24-prix-et-contrats.md) | Prix et contrats : liste de prix CSV appliquée, période de vigueur, quarantaine d'une variation (acceptation, rejet motivé), seuil du tenant, fichier rejeté avec rapport par ligne, contrats, sites et prix convenus ; édition concurrente, isolement et refus | EF-09, EF-43, ENF-05, ENF-24 | VF-03 |
| [25-recettes](scenarios/25-recettes.md) | Bottin de recettes : un mets, une recette, une version active ; brouillon complet (rendement, maintien, ustensiles), allergènes calculés des denrées, refus nommant les champs, version incomplète, nouvelle version qui remplace l'active, mise à l'échelle ; proposer sans activer, édition concurrente, isolement | EF-01, EF-03 à EF-07, ENF-05, ENF-11, ENF-24 | VF-04 |
| [26-licences-historisees](scenarios/26-licences-historisees.md) | Licences historisées : relevé quotidien ajouté à l'historique, second passage du jour sans effet, période vide, période inversée refusée, lecture par la console ; moindre privilège et isolement | ENF-11, ENF-16, ENF-24 | VF-32 |
| [27-portee-tarification](scenarios/27-portee-tarification.md) | Portée de la tarification : le fournisseur rattaché voit et charge ses seules listes, sans contrats ni seuil en écriture ; le chef de site d'un prestataire lit les prix et contrats des fournisseurs sous contrat sur son site, sans charger ; périmètre rendu par les références | EF-09, EF-52, ENF-11, ENF-24 | VF-03b |
| [28-gabarits-recettes](scenarios/28-gabarits-recettes.md) | Gabarits de recette : une composante (la protéine) se remplace par une denrée de la même catégorie, à sa quantité ; la variante choisie est mise à l'échelle et ses allergènes recalculés sans créer de recette ; substitut d'une autre catégorie, choix non prévu ou mal formé refusés ; substitut retiré bloquant l'activation | EF-02, EF-03, EF-05 | VF-05 |
| [30-valeur-nutritive](scenarios/30-valeur-nutritive.md) | Valeur nutritive de la recette : unité « gramme » désignée par le tenant (verrou de version, portée de tout le tenant), valeur par portion arrondie pour l'étiquette, variante recalculée sans créer de recette, denrée sans valeurs nommée et jamais comptée à 0 ; autre tenant, version inconnue et lecture sans permission refusés | EF-30, EF-02 | VF-05b |
| [31-menus-regles-validation](scenarios/31-menus-regles-validation.md) | Menus d'un cycle : repas composés sur la version lue, règles de composition (répétition, classement par familles ; les autres stratégies : scénario 76), contrôles nommant leurs facteurs, soumission, approbation ou retour par une autre personne que l'auteur, historique des modifications, coût prévisionnel par convive jamais compté à 0 $ | EF-11, EF-18, EF-20, EF-27 | VF-08 |
| [34-production-surplus-pertes](scenarios/34-production-surplus-pertes.md) | Production planifiée, produite et servie avec écart motivé au-delà du seuil du tenant, surplus rangé et utilisable jusqu'à sa limite de conservation, pertes classées par catégorie et cause désignées, valorisées pour qui lit les coûts, corrigées une seule fois, dépassement de la production à confirmer | EF-45, EF-46, EF-50, EF-63 | VF-13 |
| [33-inventaire](scenarios/33-inventaire.md) | Inventaire théorique, ajustements motivés, prises d'inventaire, valeur et bilan | EF-31, EF-32, EF-33, EF-35 | VF-11 |
| [37-receptions](scenarios/37-receptions.md) | Réception des commandes : bon de livraison, constats de qualité et de conformité, retours motivés et substitutions, attestation du chef qui fige la réception, entrée en inventaire au prix convenu, demande de remboursement au canal du fournisseur ; production et pertes de denrées retirées de l'inventaire théorique | EF-39, EF-40, EF-41, EF-42, EF-33 | VF-10 |
| [36-rapports-couts](scenarios/36-rapports-couts.md) | Rapports de coûts : période et périodicité, consolidation par recette, menu, site, prestataire ou organisation, comparaison de deux périodes avec attribution de l'écart (prix, ingrédients, recettes), évolution, export CSV ; portée (rapports et coûts lus sur le site), paramètres nommés, refus | EF-13, EF-14, EF-15, EF-16 | VF-24 |
| [42-tableaux-de-bord](scenarios/42-tableaux-de-bord.md) | Tableaux de bord par profil : terrain d'un site, profil proposé, direction comparée, indicateurs filtrés par les permissions, tableau vide sans lecture ; profil inconnu, site pour l'organisation, site hors portée | EF-60 | VF-25 |
| [38-lots-congelation](scenarios/38-lots-congelation.md) | Lots créés à l'entrée ou inscrits sur le stock hors lot, premier périmé premier sorti, délai d'échéance du tenant, registre de congélation avec date limite calculée d'une durée du référentiel, lot congelé séparé du lot frais, retrait d'une denrée par l'inventaire ; refus, isolement | EF-34, EF-44 | VF-12 |
| [43-recommandations-menus](scenarios/43-recommandations-menus.md) | Recommandations de menus expliquées par leurs facteurs (ingrédients communs, mets appréciés, réemploi des surplus), période bornée, décision d'une personne tracée sur la version lue, refus motivé, proposition décidée retirée ; réemploi daté d'un surplus lu au registre ; refus, isolement | EF-26, EF-48, EF-49 | VF-19 |
| [40-reprise-donnees](scenarios/40-reprise-donnees.md) | Reprise des données : gabarits bilingues, lot validé ligne par ligne sans rien écrire, rapport par ligne et par champ, application par les commandes du catalogue, rejeu et second dépôt sans doublon, version lue, fichier hors gabarit et type inconnu refusés, moindre privilège et isolement | EF-59, ENF-11, ENF-24 | VF-29 |
| [44-traiteur](scenarios/44-traiteur.md) | Service de traiteur : demande du résident sur un type désigné par le tenant et au-delà du délai minimal du tenant, « Mes demandes », examen par le chef (acceptation chiffrée au coût de revient masqué sans accès aux coûts, refus motivé, précision et réponse), annulation, service qui sort la proposition de l'inventaire ; autre résident, autre tenant et refus | EF-57, EF-33 | VF-30 |
| [39-transactions-intersites](scenarios/39-transactions-intersites.md) | Transactions intersites : envoi au coût moyen pondéré (mouvement TRANSFERT), stock insuffisant et site identique refusés, réception motivée et charge interne à la valeur reçue, entrée au coût d'expédition, seuil d'approbation, approbation par une autre personne que l'expéditeur, refus motivé sans sortie de stock ; permission et isolement | EF-54 | VF-23 |
| [45-controle-prix-factures](scenarios/45-controle-prix-factures.md) | Contrôle hebdomadaire des prix facturés : saisie de la facture (numéro unique par fournisseur, lignes et commande validées), surfacturation, quantité au-delà de la reçue et sous-facturation en écart avec leurs facteurs, tolérance du tenant, écarts seulement ; demandes de crédit et de charge (brouillon au montant de l'écart, facteurs figés, une demande en cours par ligne, émission, acceptation, règlement, refus motivé, transition invalide, version exigée), double contrôle au-delà du seuil ; permissions et isolement | EF-43 | VF-21 |
| [51-budgets-et-information-financiere](scenarios/51-budgets-et-information-financiere.md) | Budgets et information financière : budget d'un site servi par son prestataire, approbation par une autre personne (jamais par l'auteur), révision en brouillon pendant que l'approuvée mesure, version exigée, budget unique par site et exercice, champs invalides nommés ; consommation par trimestre et fréquence inconnue refusée ; seuils d'alerte sur la version lue ; journal, comptes à payer, débours sur facture inconnue ; vue du gérant prestataire (ses sites, prévisionnel hebdomadaire saisi, site hors portée, montant négatif) ; permission absente et autre tenant | EF-51, EF-52, EF-53 | VF-22 |
| [41-quantites-recommandees](scenarios/41-quantites-recommandees.md) | Quantités recommandées par mets : présences prévues, part du mets, portions servies par convive, surplus utilisables signalés ou déduits, facteurs publiés ; paramètres versionnés du tenant, refus | EF-25, EF-64, ENF-35, ENF-11 | VF-18 |
| [47-simulation-scenarios](scenarios/47-simulation-scenarios.md) | Simulation de scénarios : variations des présences, remplacement, prix et part d'un mets sans rien écrire dans le cycle ; indicateurs comparés et facteurs publiés ; scénarios enregistrés recalculés à la lecture, comparés à deux ou trois, appliqués par les seuls remplacements sur la version lue ; refus, moindre privilège et isolement | EF-28, ENF-11, ENF-24 | VF-20 |
| [48-synchronisation-tablette](scenarios/48-synchronisation-tablette.md) | Tablette hors ligne : sites synchronisables, données du site (réception en cours, motifs, validité de 72 h par défaut), constat et compte rejoués et appliqués, rejeu d'une même clé sans second effet, conflit sur version dépassée ou réception attestée, saisie trop ancienne refusée, lot vide refusé ; permission et isolement | EF-38, EF-58, ENF-15 | VF-15 |
| [49-anomalies](scenarios/49-anomalies.md) | Anomalies de saisie calculées à la lecture : corrections répétées signalées avec leurs facteurs (auteur réduit au rôle), analyses faussées et écran où corriger ; traitement en ajout seul (justifier ou exclure exige un motif) ; journal d'audit des saisies (auteur nommé seulement pour qui l'identifie) ; seuils versionnés du tenant, détecteur désactivé ; refus, portée | EF-62, EF-63 | VF-31 |
| [50-echanges-fournisseurs](scenarios/50-echanges-fournisseurs.md) | Échanges fournisseurs : stratégies publiées, connecteur réglé qui tire la liste de prix et journalise l'échange, hôte non autorisé refusé, état des envois de bons, avis de livraison non signé refusé ; moindre privilège et isolement | EF-09, EF-37, EF-41, ENF-11, ENF-24 | VF-28 |
| [52-federation-scim](scenarios/52-federation-scim.md) | Fédération du tenant : jeton SCIM émis une fois et révocable, groupes provisionnés et leurs rôles, second facteur de l'administration sans auto-enfermement ; refus | ENF-08 à ENF-11 | VF-26 |
| [65-reprise-inventaire-ouverture](scenarios/65-reprise-inventaire-ouverture.md) | Reprise de l'inventaire d'ouverture : gabarit bilingue, entrée « reprise » au coût repris, rejeu sans doublon, ligne fautive nommant sa colonne, site déjà exploité refusé, site inconnu sans l'écriture de l'inventaire | EF-59, EF-33, ENF-11 | VF-49 |
| [68-composition-tableau-de-bord](scenarios/68-composition-tableau-de-bord.md) | Composition du tableau de bord par profil : profil du tenant rattaché au rôle, budget non lu annoncé indisponible, retour à la composition du tenant au retrait, un rôle dans un seul profil, version lue exigée ; moindre privilège | EF-60, ENF-11, ENF-24 | VF-52 |
| [72-compteur-et-conservation-des-avis](scenarios/72-compteur-et-conservation-des-avis.md) | Compteur des avis d'alertes non lus pour l'en-tête, remis à jour après lecture, propre à chaque personne ; conservation des avis : 90 jours sans durée du tenant, durée du tenant prévalant, durée de moins d'une semaine refusée | EF-47, ENF-05 | VF-56 |
| [74-avis-alertes-par-courriel](scenarios/74-avis-alertes-par-courriel.md) | Résumé des avis d'alertes par courriel : consentement explicite exigé, un seul courriel par passage dans la langue choisie, retrait qui arrête les envois, plafond quotidien du tenant borné ; moindre privilège | EF-47, ENF-05, ENF-11 | VF-59 |
| [75-prix-facture-hors-prix-convenu](scenarios/75-prix-facture-hors-prix-convenu.md) | Sixième contrôle de cohérence « prix facturé hors prix convenu » : au catalogue, actif, réglé en pourcentage puis en montant de la ligne sur la version lue ; montant hors bornes refusé et nommé comme un montant | EF-63, EF-43 | VF-60 |
| [76-regles-de-composition](scenarios/76-regles-de-composition.md) | Règles de composition exercées, violées puis respectées : même base au même repas, accords, un seul plat « plus cher », popularité minimale ; mets apprécié ou réutilisant les denrées proposé avec ses facteurs | EF-20, EF-21, EF-22, EF-24, EF-26, EF-49 | VF-62 |
| [77-contrat-de-l-api](scenarios/77-contrat-de-l-api.md) | Contrat publié de l'API : authentification, erreurs et limites annoncées, chaque opération demandée sans jeton, page et fréquence bornées | ENF-03 | VF-62 |
| [78-documentation-et-composantes](scenarios/78-documentation-et-composantes.md) | Documentation confrontée au produit : services de l'hébergeur, bibliothèques et licences, dictionnaire contre la base réelle, index et aide bilingue | ENF-01, ENF-06, ENF-07, ENF-22 | VF-62 |
| [79-exploitation-declaree](scenarios/79-exploitation-declaree.md) | Déploiement et chaîne d'intégration versionnés : régions canadiennes, disponibilité, relève, alertes cataloguées, pare-feu, chiffrement, images tracées, contrôles bloquants | ENF-02, ENF-13, ENF-14, ENF-17, ENF-20, ENF-25, ENF-27, ENF-28 | VF-62 |
| [80-protections-a-l-execution](scenarios/80-protections-a-l-execution.md) | En-têtes, route non déclarée, erreur sans détail technique, jeton absent de la base, journal altéré dénoncé, accès anormal détecté au journal des accès (échecs de connexion et exports réels) suivi jusqu'à son rapport | ENF-25, ENF-27, ENF-28, ENF-29 | VF-62, VF-76 |
| [86-date-ouverture-inventaire](scenarios/86-date-ouverture-inventaire.md) | Date d'ouverture saisie à la reprise de l'inventaire : bilan du jour d'ouverture, rejeu à une autre date sans doublon, date future, en période close ou après un mouvement du site refusée | EF-59, EF-33, EF-35 | VF-64 |
| [89-part-du-prestataire](scenarios/89-part-du-prestataire.md) | Part du budget du prestataire : sur un site partagé, le gérant ne voit que le budget et la consommation de son prestataire ; budget du prédécesseur introuvable, filtre sur un autre prestataire vide ; le donneur d'ordre garde tout | EF-51, EF-52, EF-53, ENF-24 | VF-75 |
| [90-couts-des-menus](scenarios/90-couts-des-menus.md) | Coûts des menus : variante d'un gabarit servie au repas du cycle, tracée et chiffrée plat par plat (partielle sans prix, jamais à 0 $) ; substitution non prévue refusée ; stratégie du coût par convive du tenant, repli publié sur les parts égales, `If-Match` exigé, choix réservé à la configuration du menu | EF-11, EF-02, EF-18, EF-27 | VF-89 |
| [91-reception-complete](scenarios/91-reception-complete.md) | Réception complète : moitié livrée attestée avec le reliquat attendu, réception suivante sur un nouveau bon, solde motivé du reliquat ; lot rangé au lieu choisi au constat ; substitut choisi parmi les offres du fournisseur entré sous sa propre identité ; refus nommant le champ | EF-39, EF-41 | VF-91 |
| [98-pertes-par-cause-et-prestataire](scenarios/98-pertes-par-cause-et-prestataire.md) | Pertes par cause et par catégorie du tenant (rapport, export), cause refusée aux portions servies ; la perte d'hier va au prestataire qui desservait le camp hier ; sans axe ni part de prestataire, aucune tranche | EF-50, EF-14 | VF-98 |
