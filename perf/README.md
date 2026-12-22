# Tests de performance (JMeter) — plateforme VinaFoodService

Projet **indépendant** (PERF-01) : aucun code applicatif, rien d'importé de `backend/` ni de `frontend/` ; il ne parle à l'API
que par HTTP. Les cibles (classes, SLO par opération) viennent **uniquement** de
[`docs/performance/sli-slo-sla.md`](../docs/performance/sli-slo-sla.md) : `verifier-slo` les y lit, rien n'est recopié ici.

```
perf/
├── plans/      un plan par lot d'opérations (st13.jmx…) — générés par outils/generer-plans (catalogue déclaratif)
├── donnees/    CSV d'entrée (séparateur « ; », en-tête) — générés par outils/generer-donnees (graine fixe)
├── outils/     generer-donnees · generer-plans · executer.sh · verifier-slo
└── rapports/<date>_<plan>/   verdict.md, tableau-de-bord/ (HTML JMeter), resultats.jtl, jmeter.log
```

Prérequis : JMeter 5.6 (`jmeter` dans le `PATH`), Python ≥ 3.10, `curl`, `openssl`.

## 1. Environnement de mesure

Base dédiée `vinafood_perf` et API en profils `local,perf` (le profil `perf` ajoute le contexte Liquibase `volume` :
400 000 patients répartis sur trois tenants qui partagent les tables — le tenant mesuré et deux voisins).

```bash
docker compose up -d --wait postgres
docker exec vinafood-postgres psql -U vinafood_proprietaire -d postgres -c "CREATE DATABASE vinafood_perf OWNER vinafood_proprietaire"
cd backend && ./mvnw -q package -DskipTests
VINAFOOD_DB_URL=jdbc:postgresql://localhost:55446/vinafood_perf java -Xmx2g -jar target/vinafood-api-0.1.0-SNAPSHOT.jar \
  --spring.profiles.active=local,perf          # premier démarrage ≈ 13 min (chargement du volume), ensuite ≈ 30 s
```

## 2. Exécuter

```bash
perf/outils/generer-donnees                   # si les CSV doivent être régénérés
perf/outils/generer-plans                     # après toute modification du catalogue
perf/outils/executer.sh st13 10 120           # plan, utilisateurs simultanés, durée (s) ; code 1 si un SLO échoue
```

Unicité par tir : les NAM créés valent `PERF` + code de tir (minute courante) + compteur ; les types d'identifiant créés,
`PERF-<tir>-<n>`. Rejouer le même tir dans la même minute provoquerait des 409 : attendre la minute suivante.

### Variante conteneurisée (sans JMeter ni Python sur le poste — ADR 0010)

```bash
VINAFOOD_PROFILS=local,perf VINAFOOD_BASE=vinafood_perf docker compose --profile perf run --rm perf mt04 10 120
```

L'image `perf` (JMeter 5.6.3, empreinte vérifiée) monte le dépôt et vise l'API conteneurisée (`HOTE=api`) ; les rapports
restent dans `perf/rapports/`.

## 3. Plans disponibles

Les plans couvrent le **socle** conservé de la plateforme ; leurs identifiants (`st13`, `mt03`…) sont hérités du socle et ne
renvoient à aucun récit de l'appel d'offres de référence. Les plans des modules d'antibiogouvernance (`pharmacie`,
`microbiologie`, `consommation`, `decision`, `suivi`, `intervention`, `rapport`) s'ajoutent avec leur code (§4).

| Plan | Module | Opérations mesurées |
|---|---|---|
| `mt01` | `locataire` | Console de la plateforme : tenants, suspension, réactivation ; contrôle du tenant actif |
| `mt03` | `organisation` | Régions, sites et lieux de stockage |
| `mt04` | `referentiel`, `organisation` | Catalogues, valeurs, correspondances, résolution des codes source |
| `mt05` | `audit` | Journal de configuration, versions, vérification de la chaîne, export de preuve |
| `mt06` | `configuration` | Session et composition du tableau de bord |
| `mt07` | `identite` | Rôles, utilisateurs, attributions |
| `mt08`, `mt08b` | `notification`, `retention` | Destinataires et boîte d'envoi ; durées de conservation et registre des purges |
| `mt09`, `mt09c` | `portabilite`, `audit` | Export complet en flux ; journal des consultations, isolement, dossier de preuves |
| `mt10a`, `mt10b`, `mt10c` | `locataire` | Modules par tenant ; offres et abonnements ; taxes et préfactures |
| `mt11` | `configuration` | Aide contextuelle |
| `vf02` | `catalogue`, `referentiel`, `organisation` | Jeu « volume » (`vf02-denrees.csv`, 2 000 denrées par tenant) : listes de choix, page de la liste, recherche par code fournisseur, fiche avec valeurs nutritives ; lectures seules (les tenants de mesure n'ont pas de catalogues désignés, les écritures se mesurent en fin de semaine) (VF-02) |
| `vf03-prix-contrats` | `tarification`, `catalogue`, `organisation` | Jeu « volume » (`vf03-listes-prix.csv`, 52 listes de prix appliquées par tenant, ≈ 80 lignes chacune) : résumé de la quarantaine, page des listes, filtre par fournisseur, fiche d'une liste, page de ses lignes, contrats d'un fournisseur. Second groupe (`-JfilsChargement`, 1 fil par défaut) : chargement de `vf03-liste-prix-5000.csv` (plafond de 5 000 lignes ; les 400 articles de P4, puis 4 600 codes inconnus : liste rejetée, chaque ligne et chaque erreur écrites) pour le fournisseur de `vf03-chargement.csv`, en vigueur le jour du tir ; chaque tir ajoute des listes au tenant de mesure (ajout seul) (VF-03). Groupes « périmètre » (`-JfilsPerimetre`, 2 fils chacun ; tarification volume-003) : `perf-fournisseur`, rattaché au fournisseur P4, lit ses listes, son résumé et ses références ; `perf-chef-site`, rattaché au prestataire P1, lit les listes et contrats des fournisseurs sous contrat sur ses sites et ses références — jetons `jetonFournisseur` et `jetonChefSite` fournis par `executer.sh` (VF-03b) |
| `vf04-recettes` | `recette`, `referentiel` | Jeu « volume » (`vf04-recettes.csv`, 1 500 recettes par tenant, version active de 8 ingrédients et 5 étapes, un brouillon pour une recette sur dix) : listes de choix, page du bottin, recherche par nom sur les recettes actives, fiche et historique, version 1 mise à l'échelle (48 à 320 portions). Préparation : un catalogue de types de plat du tir, désigné (le jeu « volume » n'en désigne aucun). Second groupe (`-JfilsEcriture`, 2 fils par défaut) : denrées proposées, création d'une recette, relecture de sa version d'agrégat (ETag), modification de la fiche, saisie du brouillon (1 ingrédient, 2 étapes), activation, ouverture d'une nouvelle version, chaque écriture sur la version lue (If-Match) ; ajout seul (VF-04) |
| `vf04b-photos` | `recette`, `referentiel` | Aucun jeu préchargé. Préparation : un catalogue de types de plat du tir, désigné. Groupe d'écritures (`-JfilsEcriture`, 2 fils par défaut) : une recette par itération (l'album est plafonné à 10), ajout d'une image fictive réaliste (`vf04b-photo.jpg`, JPEG généré de 4 000 × 3 000 px, 3,8 Mio, orientation EXIF 6, envoyé brut en `image/jpeg` : décodage sous-échantillonné, rotation, réduction à 2 048 px et réencodage mesurés), album, contenu, texte de remplacement sur la version lue (If-Match), retrait ; ajout seul des recettes (VF-04b) |
| `vf05b-nutrition` | `recette`, `catalogue` | Jeu « volume » (`vf04-recettes.csv`, 1 500 recettes de 8 ingrédients, 300 gabarits) : paramètre « unité gramme », valeur nutritive par portion de la version 1 et d'une variante de gabarit, calculée à la lecture. Préparation : l'unité principale des denrées du jeu est désignée comme « gramme » sur la version lue (If-Match), pour que chaque ingrédient soit pesé (VF-05b) |
| `vf06-couts` | `cout`, `tarification`, `catalogue`, `recette` | Jeu « volume » (`vf06-couts.csv` : sites desservis par les 5 contrats du jeu, page des coûts sur 1 500 recettes actives de 8 ingrédients, pages de 20) : coûts calculés à la lecture au site, fournisseurs du site, bornes des intervalles. Préparation : un catalogue de types de plat du tir, désigné. Second groupe (1 fil) : bornes du type du tir relues puis remplacées sur la version lue (If-Match) (VF-06) |
| `vf13` | `production`, `organisation`, `referentiel`, `recette`, `cout` | Jeu « volume » (`vf07-cycles.csv`, 22 sites par tenant, 90 jours de production, surplus et pertes) : référentiels du site, journée d'hier, surplus utilisables, pertes des 7 derniers jours, mets, denrées, paramètres. Préparation : un lieu de stockage du tir rangé au premier site, types de repas, catégories et causes désignés par le jeu, premier mets du bottin. Second groupe (1 fil) : production d'hier corrigée sur place, surplus inscrit, perte confirmée au-delà de la production (VF-13) |
| `vf07` | `prevision`, `menu`, `organisation`, `referentiel` | Jeu « volume » (`vf07-cycles.csv`) : contingents, durée proposée, cycles paginés d'un site, détail et calendrier de 28 jours ; cycle calé créé, journée d'exception prévue puis retirée ; préparation : journées thématiques désignées et un contingent cédulé (VF-07) |
| `vf11-inventaire` | `inventaire`, `organisation`, `catalogue`, `referentiel` | Jeu « volume » (2 000 entrées à l'installation 1 du tenant mesuré) : valeur par site, synthèse, 2 000 positions paginées, journal paginé, bilan de 30 jours, prises du site ; préparation : motif d'ajustement du tir désigné ; second groupe (2 fils) : ajustements motivés au même site, sérialisés par verrou consultatif (VF-11) |
| `vf24` | `pilotage`, `production`, `cout`, `recette`, `organisation`, `referentiel` | Jeu « volume » (22 sites par tenant, 90 jours de production du jeu VF-13) : références, mois précédent comparé au mois d'avant consolidé par site, par recette (page), par organisation et par menu pour un site, évolution de 6 mois ; second groupe (1 fil) : exports CSV et PDF du rapport par recette (VF-24, ADR 0128) |
| `vf51` | `pilotage`, `approvisionnement`, `inventaire`, `prevision`, `organisation`, `referentiel` | Jeu « volume » (stock du jeu VF-11, réceptions du jeu VF-10, contingents du jeu VF-07) : références, valeur d'inventaire du mois précédent comparée par site, achats par fournisseur (page) et par famille d'aliments pour un site, coût par convive de l'organisation, évolution de 6 mois du coût par convive ; second groupe (1 fil) : export CSV des achats et PDF de la valeur d'inventaire (VF-51, ADR 0179) |
| `vf12-lots-congelation` | `inventaire`, `organisation`, `referentiel` | Jeu « volume » (2 000 lots et 200 congélations à l'installation 1 du tenant mesuré, durées de conservation désignées) : lots paginés du premier périmé, lots à échéance, registre de congélation paginé, références de congélation ; second groupe (2 fils) : inscription en lot et congélation au même site, sérialisées par verrou consultatif (VF-12) |
| `vf23` | `finance`, `inventaire`, `organisation`, `catalogue`, `recette`, `referentiel` | Jeu « volume » (stock du jeu VF-11 à l'installation 1 du tenant mesuré) : références, recherche de denrées, mets, transferts envoyés du site 1 et reçus du site 2 (paginés), seuil ; préparation : types de charge interne du tir désignés ; second groupe (2 fils) : envoi de 0,001 kg expédié au coût moyen pondéré sous le verrou du site émetteur, puis réception à la version lue (`If-Match`) et charge interne sous le verrou du site bénéficiaire, jamais deux verrous de site par transaction ; ajout seul (VF-23, ADR 0134) |
| `vf58` | `finance`, `inventaire`, `organisation`, `catalogue`, `referentiel` | Jeu « volume » (stock et lots des jeux VF-11 et VF-12 à l'installation 1 du tenant mesuré) : lots transférables d'une denrée au site 1, premier périmé d'abord ; préparation : types de charge interne du tir désignés ; second groupe (2 fils) : envoi de 0,001 kg du site 1 au site 2, puis annulation motivée en transit à la version lue (`If-Match`) : retour des quantités et des lots à l'émetteur sous le verrou de son site, sans charge interne ; ajout seul (VF-58, ADR 0185) |
| `vf21` | `finance`, `approvisionnement`, `tarification`, `organisation` | Jeu « volume » : références du contrôle des prix, contrôle de la semaine ISO courante calculé à la lecture (réceptions et prix lus par les ports publiés, au plus 300 factures), écarts seulement, demandes de crédit et de charge paginées, tolérances ; lectures seules, aucune facture créée par le tir (VF-21, ADR 0147) |
| `vf15` | `synchronisation`, `approvisionnement`, `inventaire`, `organisation`, `referentiel` | Jeu « volume » (installation 1 du tenant mesuré) : sites synchronisables, données du site téléchargées (réceptions en cours, motifs de retour, prise en cours, validité) ; second groupe (5 fils) : rejeu d'un lot d'une saisie sous une clé neuve à chaque envoi (réservation de la clé, fenêtre hors ligne, délégation au module cible, qui refuse une prise absente : rien d'autre n'est écrit) (VF-15, ADR 0102, 0153) |
| `vf40` | `synchronisation`, `production`, `inventaire`, `organisation` | Jeu « volume » (installation 1 du tenant mesuré) : données du site avec les registres (lieux, journée de production, registre de congélation, denrées à inscrire en lot), durée hors ligne ; second groupe (5 fils) : rejeu d'un lot d'une inscription de lot et d'une sortie du congélateur sur des identifiants neufs, refusées par les commandes de l'inventaire : rien n'est écrit (VF-40, ADR 0168) |
| `vf41` | `finance`, `integration` | Jeu « volume » : export CSV du contrôle de la semaine ISO courante (tout et écarts seulement, ≤ 300 factures), file de reprise des imputations budgétaires (toutes et abandonnées) ; second groupe (1 fil) : rechargement complet des budgets (`complet=true`), contre la stratégie réglée du connecteur (démonstration, ou `simulation` sous le profil `perf`, volumes `vinafood.integration.comptable.simulation.*`) ; dépôt et téléchargement des pièces jointes en fin de semaine (VF-41, ADR 0169) |
| `vf42` | `menu`, `recette`, `organisation` | Jeu « volume » : menu du jour du premier site consultable, puis d'un site désigné (`vf07-cycles.csv`) au jour courant ; sites de la portée `menu.consulter-jour`, cycle approuvé, mets et allergènes publiés ; rien n'est écrit (VF-42, ADR 0170) |
| `vf44` | `finance` | Jeu « volume » : référentiel des taux de change (tous, puis le dollar américain), paramètres financiers avec la devise de tenue, comptes à payer et journal de l'exercice portant le montant d'origine et le taux d'une pièce étrangère (jointure latérale sur la facture) ; second groupe (1 fil) : ajout d'un taux daté du jour (VF-44, ADR 0172) |
| `vf45` | `finance` | Jeu « volume » : consommation de l'exercice dont les écritures sont attribuées par date au budget de chaque prestataire (cumuls par site et par jour en une requête agrégée ; parts et non attribué publiés), filtrée par un prestataire, puis budgets d'un site avec leur période de service (VF-45, ADR 0173) ; groupe « gérant d'un prestataire » (`-JfilsPrestataire`, 0 fil par défaut, jeton `jetonChefSite` d'une personne rattachée qui lit les budgets) : sa seule part — consommation attribuée à ses budgets, journal filtré sur leurs périodes, ses budgets (VF-75, ADR 0195) |
| `vf47` | `integration` | Jeu « volume » : lecture du profil OData du connecteur comptable (défaut en version 0, ou profil enregistré) sous `integration.connecter` ; rien n'est écrit (VF-47, ADR 0175) |
| `vf34-charge` | toutes | **Tir composite ENF-12 (VF-34)** : six populations (conseillère, chef sur tablette — un par site —, chef du site 1, gérant du prestataire sous `jetonChefSite`, fournisseur sous `jetonFournisseur`, administratrice, résident), en lecture et en écriture, réflexion uniforme de `reflexion` à `reflexion + reflexionVariation` ms (3 à 7 s), montée `montee` (120 s), durée `duree` (600 s) ; la part de chaque population est un pourcentage de `fils` (50 par défaut). Nominal : `outils/executer.sh vf34-charge 50 720 -Jmontee=120` ; dépassement : `… vf34-charge 100 720 -Jmontee=120`. Liste de prix du fournisseur : `vf34-liste-prix-80.csv` ([rapport](../docs/performance/rapport-tir-charge-enf12.md)) |
| `st01`, `st01bis`, `st15` | `integration`, `laboratoire` | Réception ADT et ORU^R01 par HTTP ; réception MLLP |
| `st10` | `integration` | Rapports des lots de migration |
| `st12a` | `incident` | Seuils de détection et registre des événements de sécurité |
| `st13` | `patient`, `referentiel` | Patients, recherche, démasquage ; types d'identifiant |
| `st18` | `parcours` | Taux de réadmission |
| `vm01` | `pharmacie` | Référentiel des antimicrobiens : liste paginée, paramètres, création, DDD datée, surveillance (VM-01) |
| `vm04` | `integration`, `pharmacie` | RAS^O17 GespharX après admission : traduction, ajout, accusé ; lecture des administrations de l'usager (VM-04) |
| `vm05` | `microbiologie`, `integration`, `laboratoire` | Antibiogrammes Softmic : ORU^R01 à 20 sensibilités, préliminaire puis final, fiche de l'usager (VM-05) |
| `vm07` | `consommation`, `pharmacie`, `parcours` | Consommation d'octobre 2026 du jeu volume : DDD, DOT, LOT par unité et par molécule, dimensions, conversions d'unités (VM-07) |
| `vm08` | `suivi`, `pharmacie`, `laboratoire`, `microbiologie`, `parcours`, `audit` | Ligne du temps d'usagers du jeu « volume » : composition à la lecture, consultation consignée (VM-08) |
| `vm10` | `decision`, `integration`, `pharmacie` | Dépistage (RAS^O17 d'une molécule sous surveillance → délai jusqu'à l'alerte, boîte d'envoi), liste de travail (pages en base 1, filtres, fiche), vue / report / impertinence sur la version lue, règle rédigée puis approuvée ou refusée par une autre personne (`jetonApprobateur`, identite volume-031) (VM-10) |
| `vm11` | `decision`, `referentiel`, `patient` | Antibioprophylaxie : types de chirurgie, cas d'une période (pages, fiche), conformité d'un mois calculée à la lecture (≈ 400 chirurgies), saisie puis annulation d'un cas sur la version lue (VM-11, ADR 0051) |
| `vm12` | `intervention`, `referentiel`, `identite`, `patient` | Interventions du jeu « volume » : liste paginée et filtrée (en attente, type), fiche et historique, catalogues désignés ; écriture par fil d'une intervention neuve pour un usager du jeu (recherche), suivi puis correction sur les versions qu'il vient d'écrire (VM-12) |
| `vm13` | `intervention`, `referentiel`, `identite`, `patient` | Notes évolutives : modèle du jeu « volume » (volume-vm13-001), intervention puis note générée par fil, version reprise sur la version 0, lecture, signature sur la version 1 (compte local du jeu, identite volume-vm13b-signature), vérification et PDF/A (VM-13, VM-13b) |
| `vm15` | `rapport`, `consommation`, `decision`, `intervention`, `microbiologie`, `identite` | Rapports : rapport préconfiguré du jeu « volume » (volume-vm15-001, consommation d'octobre 2026) exécuté, rapports ad hoc des quatre types, exports CSV, XLSX et PDF/A, révision du modèle sur la version lue par un seul fil (VM-15, ADR 0055) |
| `vm16` | `rapport`, `consommation`, `microbiologie`, `identite` | Corrélations sur le jeu « volume » : octobre 2026 par installation et mois, puis janvier à octobre par installation et trimestre — consommation par tranche, antibiogramme cumulé et isolats par niveau et tranche, coefficients de Pearson (VM-16, ADR 0056) |

### Outils de VF-34

- `outils/executer.sh <plan> <fils> <durée> [-Jpropriété=valeur…]` : les propriétés supplémentaires vont à JMeter (`-Jmontee`, `-Jreflexion`).
- `outils/synthetiser-tir <resultats.jtl> [ressources.csv]` : débit, p50/p95/p99 par opération, cibles globales d'ENF-12 (lectures < 300 ms, écritures < 800 ms) et ressources ; complète `verifier-slo`, qui reste la porte.
- `outils/proxy-latence <port> <hôte:port> <délai_ms> [débit_kio_s]` : mandataire TCP qui ajoute une latence (et un débit plafonné) entre JMeter et l'API, sans droits d'administration ; `PORT=<port> outils/executer.sh …` joue le plan à travers lui (géographie, ENF-12).
- Un groupe qui partage une valeur extraite aux autres groupes le fait par `partage()` (post-traitement, après l'extraction), jamais par un préprocesseur attaché à la requête qui l'extrait.
- Deux tirs d'un même plan dans la même minute partagent leur code de tir (`date +%M`) : les créations de la préparation rendent 409.

Vérification sans API (à faire après toute modification du catalogue) : `outils/generer-donnees && outils/generer-plans`, puis
s'assurer que chaque échantillon des plans a sa ligne au §3 de `docs/performance/sli-slo-sla.md` (sinon `verifier-slo` rend
« opération sans engagement »).

## 4. Ajouter un lot d'opérations

1. Ajouter ses opérations au §3 de `docs/performance/sli-slo-sla.md` (`ContratApiDocumentationTest` l'exige pour toute
   opération de l'OpenAPI).
2. Ajouter ses CSV dans `outils/generer-donnees` et ses requêtes dans le catalogue de `outils/generer-plans`.
3. Étendre le contexte Liquibase `volume` si le module crée une table.
4. Exécuter le profil nominal et consigner le statut dans le document des SLO.
