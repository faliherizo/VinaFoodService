# Rapport du tir de charge — ENF-12 (VF-34)

> **Statut : mesure de l'éditeur sur un poste de développement, 6 décembre 2026.** Elle établit la méthode, le scénario et les
> ordres de grandeur ; elle ne remplace pas le tir de recette sur l'environnement de préproduction AWS (ca-central-1), qui
> seul engage le niveau de service ([SLI, SLO et SLA](sli-slo-sla.md)).

## 1. Exigence

ENF-12 (Devis 4.10) : **50 utilisateurs simultanés sans dégradation**, rafraîchissement imperceptible, performance selon la
géographie (régions éloignées), calculs de masse rapides. Cibles retenues par le dossier d'analyse : **p95 < 300 ms en lecture,
< 800 ms en écriture**, calculs lourds asynchrones, client léger et contenu statique sur un CDN.

Les engagements par opération (classes L1 à X1) sont ceux du [document des SLO](sli-slo-sla.md) §3 ; `verifier-slo` les y lit et
rend le verdict. Les cibles globales d'ENF-12 sont calculées en plus par `perf/outils/synthetiser-tir`.

## 2. Scénario

Plan composite `vf34-charge` (catalogue déclaratif `perf/outils/generer-plans`, aucun XML écrit à la main). Six populations
enchaînent leurs parcours principaux, en lecture et en écriture, avec un **temps de réflexion** uniforme de 3 à 7 s entre deux
écrans (`-Jreflexion`, `-JreflexionVariation`) et une **montée progressive** de 120 s (`-Jmontee`). La part de chaque population
est un pourcentage de la charge totale (`-Jfils`), si bien que le même plan sert au palier nominal et au palier de dépassement.

| Population | Part | Parcours (lecture) | Écritures |
|---|---:|---|---|
| Conseillère en alimentation | 20 % | bottin paginé, fiche et version mise à l'échelle, coûts au site, cycles, calendrier, contrôles des règles, coût prévisionnel, prévision des présences | cycle de menu calé créé |
| Chef de cuisine sur tablette (un chef par site) | 30 % | sites synchronisables, journée de production, références, pertes de la semaine, positions et lots de l'inventaire, réceptions, données hors ligne du site | production d'hier corrigée, perte confirmée, lot de la tablette rejoué |
| Chef du site 1 (stock du jeu) | 4 % | inventaire du site | ajustement motivé, sérialisé par le verrou du site |
| Gérant du prestataire | 12 % | tableau de bord « gestionnaire », alertes, rapport de coûts par site, prévisionnel et consommation du budget, contrôle des prix ; listes et contrats **dans la portée de ses sites** (jeton `perf-chef-site`) | — |
| Fournisseur (jeton `perf-fournisseur`, portée de son organisation) | 10 % | ses listes de prix, sa quarantaine, ses références | liste de prix hebdomadaire de 80 lignes déposée |
| Administratrice du tenant | 10 % | utilisateurs, rôles, anomalies, journal des saisies, paramètres des alertes | valeur ajoutée à un catalogue |
| Résident d'un camp | 14 % | ses demandes de traiteur, références | demande déposée puis relue |

Le jeton de développement ne distingue pas les rôles du tenant : sauf le fournisseur et la tarification du gérant, les
populations agissent sous l'utilisateur de mesure, qui détient toutes les permissions. La portée d'organisation (ADR 0101) n'est
donc exercée que par ces deux jetons ; un jeu « volume » de comptes par rôle reste à créer (§8).

Jeu de données : contexte Liquibase `volume` sur une base neuve `vinafood_perf` (3 tenants qui partagent les tables ; par tenant
22 sites, 2 000 denrées, 1 500 recettes de 8 ingrédients, 88 cycles, 90 jours de production, 2 000 lots, 52 listes de prix…).
Le chargement complet a pris moins de 3 minutes sur base neuve ; la dette connue de `organisation/volume.sql` (colonne `fuseau`)
ne s'est pas manifestée.

## 3. Environnement

| Élément | Valeur |
|---|---|
| Poste | macOS, 12 cœurs, 32 Go ; **partagé** : d'autres chantiers y faisaient tourner leurs essais (charge moyenne de 27 à 44, pointes à 94 sur 12 cœurs) |
| API | `java -Xmx2g -jar`, profils `local,perf`, port 8121, pool Hikari de 20 connexions |
| Base | PostgreSQL 17 en conteneur (`vinafood-postgres`), `shared_buffers` 128 Mo, `max_connections` 100 |
| Générateur | JMeter 5.6.3 sur le même poste |

Le poste saturé gonfle tous les temps mesurés ; un écart à la cible n'est retenu ci-dessous que s'il s'explique par le code
(nombre de requêtes SQL mesuré à un seul utilisateur, §5).

## 4. Résultats

Rapports : [`perf/rapports/2026-12-06_vf34-charge/verdict.md`](../../perf/rapports/2026-12-06_vf34-charge/verdict.md)
(synthèse), verdicts SLO bruts des deux paliers dans `perf/rapports/2026-12-06_130344_vf34-charge/` et
`perf/rapports/2026-12-06_131930_vf34-charge/`.

| Palier | Durée | Requêtes | Débit | Erreurs | Lectures p50 / p95 / p99 | Écritures p50 / p95 / p99 |
|---|---|---:|---:|---:|---|---|
| **Nominal : 50 utilisateurs** | 120 s de montée + 600 s | 6 447 | 9,0/s | 0 | 49 / **1 183** / 2 788 ms | 66 / **227** / 326 ms |
| — lectures hors `pilotage` | | 4 683 | | | 46 / **254** / 562 ms | |
| **Dépassement : 100 utilisateurs** | 120 s de montée + 600 s | 12 792 | 17,8/s | 0 | 43 / **1 195** / 2 824 ms | 56 / **194** / 306 ms |

Ressources (échantillons toutes les 10 s) :

| Palier | CPU de l'API (moy. / max., % d'un cœur) | Tas JVM utilisé (moy. / max.) | Collectes complètes | Connexions à la base (ouvertes max. / actives max.) |
|---|---|---|---:|---|
| 50 | 42 % / 217 % | 221 / 293 Mo | 0 | 14 / 1 |
| 100 | 77 % / 254 % | 206 / 280 Mo | 0 | 19 / 3 |

Constats :

1. **Aucune erreur**, aucune collecte complète, le pool n'approche jamais sa borne : l'API tient 100 utilisateurs ; doubler la
   charge double le débit sans dégrader les centiles. La marge est donc au moins de 2× sur le scénario.
2. **Écritures : cible tenue** (p95 de 194 à 227 ms pour 800 ms), y compris les écritures sérialisées par site (ajustements
   d'inventaire, p95 239 ms) et le dépôt d'une liste de prix de 80 lignes (p95 266 ms).
3. **Lectures : cible tenue pour tout sauf le module `pilotage`.** Hors `pilotage`, le p95 des lectures est de 254 ms. Les quatre
   lectures composées de `pilotage` dépassent leur classe T1 (2 s) : alertes (p95 7,0 s), rapport de coûts (5,0 s), tableau de
   bord « gestionnaire » (4,8 s), anomalies (4,1 s). Elles ne représentent que 8 % des lectures, mais suffisent à porter le p95
   global à 1,2 s.
4. Lectures composées des autres modules (classe L3, 1 s) : tenues — contrôles des règles d'un cycle (p95 710 ms), positions de
   l'inventaire (603 ms), prévisionnel budgétaire (548 ms), coût prévisionnel d'un cycle (520 ms).
5. Une lecture L1 (`GET /api/v1/traiteur/references`, 151 ms pour 150 ms) et la lecture des mets de la préparation (un seul
   échantillon) dépassent d'une milliseconde ou d'un échantillon : bruit d'un poste saturé, non corrigé.

## 5. Diagnostic des lectures de `pilotage`

Aucune requête SQL ne dépasse 250 ms pendant les tirs (journal `log_min_duration_statement` de la base de mesure) : aucun index
ne manque. Les mêmes lectures, jouées par **un seul utilisateur** avec la journalisation de toutes les instructions :

| Lecture | Temps | Instructions SQL | Transactions | Temps SQL cumulé |
|---|---:|---:|---:|---:|
| `GET /api/v1/pilotage/alertes` | 1,7 à 3,0 s | 3 954 | 540 | 404 ms |
| `GET /api/v1/pilotage/tableau-de-bord?profil=GESTIONNAIRE` | 0,8 à 1,4 s | 2 862 | 372 | 136 ms |
| `GET /api/v1/pilotage/anomalies` | 0,9 à 1,2 s | 2 244 | 318 | 178 ms |
| `GET /api/v1/pilotage/rapports/couts` (axe site) | 0,27 s | 218 | 30 | 28 ms |
| `GET /api/v1/menu/cycles/{id}/controles` (pour comparaison) | 0,49 s | 236 | 17 | 148 ms |

La base ne travaille que 10 à 15 % du temps : le reste est fait d'allers-retours et de démarrages de transaction. La cause est
structurelle (ADR 0149, 0155) : `CalculAlertes` interroge **chaque source pour chaque site**, l'un après l'autre (8 sources ×
22 sites), et chaque port publié ouvre **sa propre transaction en lecture seule** (`BEGIN`, `set_config` du tenant, requête,
`COMMIT`) ; la source « anomalies » rejoue à son tour les cinq détecteurs par site, et chaque appel relit les désignations et les
valeurs de catalogue (≈ 140 lectures identiques par requête). Le coût croît linéairement avec le nombre de sites du tenant.
Le rapport de coûts, rapide seul, ne dépasse que sous la contention de ces lectures et d'un poste saturé.

Aucune correction locale et sûre ne ramène ces lectures sous 2 s : ce n'est ni un index, ni une requête JPA, ni une pagination.
Pistes, par ordre de gain attendu (décidées par l'[ADR 0163](../adr/0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) : 1 à 3 appliquées par VF-34b, 4 en étape suivante ; mesures au §9) :

1. **Lecture multi-sites par source** : les ports publiés (`SurveillanceInventairePubliee`, surplus, production, prévision,
   journal des saisies) acceptent l'ensemble des sites lisibles et rendent leurs lignes en une requête par source, regroupées
   ensuite par site. 540 transactions deviennent ≈ 12 ; gain attendu d'un ordre de grandeur.
2. **Une transaction en lecture seule par lecture composée** (les ports s'y joignent) : supprime ≈ 1 600 des 3 954 instructions
   des alertes. Révise la règle « une transaction par port » des lectures composées (ADR 0050) ; la connexion reste unique.
3. **Mémoïsation des références par requête** (désignations, valeurs de catalogue en vigueur) : ≈ 140 lectures en moins.
4. **Calcul asynchrone** (ENF-12, « calculs lourds asynchrones ») : alertes et anomalies calculées à chaque événement métier
   publié ou à intervalle court, matérialisées par site, lues en une page ; l'état d'accusé reste lu à la volée. C'est la cible
   pour un tenant de 200 sites, que la lecture à la demande ne tiendra pas.

## 6. Performance selon la géographie

### Méthode

Les sites desservis sont des camps et des chantiers en région éloignée, reliés par fibre longue distance, par réseau cellulaire
ou par satellite. Le temps vu par l'utilisateur vaut à peu près **temps du serveur + allers-retours réseau × nombre d'appels de
l'écran + transfert**. Sur macOS, l'émulation par `dnctl`/`pfctl` (dummynet) ou `tc` (Linux) exige les droits
d'administration ; le projet fournit donc un mandataire sans privilège, `perf/outils/proxy-latence`, qui retient chaque bloc
`délai` ms dans chaque sens (aller-retour = 2 × délai) et peut plafonner le débit. Il ne modélise ni la perte de paquets ni la
gigue : c'est un ordre de grandeur. En préproduction, la même mesure se fait depuis un poste réellement éloigné (synthétique
CloudWatch dans une autre région, ou tablette sur le réseau du camp) et par la mesure côté client (Navigation Timing de la PWA).

### Mesure (10 utilisateurs, 180 s, plan `vf34-charge`, connexions persistantes)

| Liaison simulée | Lectures p50 / p95 | `GET /api/v1/traiteur/mes-demandes` p50 | `PUT /api/v1/production/productions` p50 | `GET /api/v1/pilotage/alertes` p50 |
|---|---|---:|---:|---:|
| Locale (référence) | 27 / 967 ms | 19 ms | 32 ms | 1 356 ms |
| Fibre longue distance : 60 ms d'aller-retour | 88 / 1 101 ms | 83 ms | 96 ms | 1 618 ms |
| Satellite géostationnaire : 600 ms d'aller-retour, 256 Kio/s | 649 / 1 613 ms | 655 ms | 632 ms | 1 978 ms |

Rapports : `perf/rapports/2026-12-06_145012_vf34-charge-reference/`, `…_145320_vf34-charge-latence-60ms/`,
`…_145726_vf34-charge-satellite-600ms/`. Constats : chaque requête paie exactement un aller-retour (connexions persistantes, pas de
nouvelle négociation) ; les réponses sont petites (≤ 15 Kio, page d'alertes comprise), si bien que le débit plafonné ne pèse
presque pas. À 60 ms, les lectures unitaires restent sous 300 ms ; par satellite, aucune requête ne peut descendre sous
l'aller-retour (≈ 600 ms) : la cible de 300 ms n'a de sens que mesurée au serveur, et l'expérience se règle côté client.

### Leviers

- **PWA hors ligne** (VF-15, ADR 0102) : la tablette du chef travaille sur ses données téléchargées et rejoue ses saisies par
  lots de 100 — un aller-retour par lot, pas par saisie ; c'est le levier décisif sur satellite.
- **Moins d'appels par écran** : un écran qui enchaîne 5 requêtes paie 5 allers-retours (3 s par satellite) ; regrouper les
  lectures d'un écran (vues composées bornées) ou les paralléliser côté client.
- **Cache HTTP** : contenu statique de la coquille sur CDN (CloudFront, ADR de déploiement) avec empreintes et `Cache-Control`
  immuable ; `ETag` déjà rendu par les lectures versionnées (ADR 0040) — l'étendre en `If-None-Match`/304 sur les références,
  stables dans la journée.
- **Compression** : aucune compression HTTP n'est activée aujourd'hui (ni Spring `server.compression`, ni CDN). Gain modeste ici
  (réponses ≤ 15 Kio), réel sur les exports et les listes longues ; à activer au CDN ou à l'équilibreur pour les types JSON et
  CSV, après revue de sécurité (attaques par compression sur des réponses mêlant secret et saisie).
- **HTTP/2 ou HTTP/3** à l'équilibreur et au CDN : multiplexage, reprise 0-RTT, moins sensibles à la perte des liaisons
  cellulaires et satellitaires.
- **Région** : ca-central-1 sert l'est du Canada ; un camp de l'Ouest ou du Grand Nord ajoute 40 à 80 ms par aller-retour sur
  fibre, davantage par satellite — sans effet tant que la PWA travaille hors ligne.

## 7. Plans des stories (10 utilisateurs, 120 s)

Chaque plan de story a été joué une fois, sans temps de réflexion (charge plus dure que le scénario composite), et le statut
des opérations mis à jour dans le [document des SLO](sli-slo-sla.md) §3. Résumé :

| Plan | Rapport | Opérations | Tenues | Hors budget (p95) | Échecs d'assertion |
|---|---|---:|---:|---|---|
| `vf02` | `2026-12-06_133156_vf02` | 3 | 3 | — | — |
| `vf03-prix-contrats` | `2026-12-06_133404_vf03-prix-contrats` | 7 | 6 | `POST /api/v1/tarification/listes-prix` 2516 ms | — |
| `vf04-recettes` | `2026-12-06_133613_vf04-recettes` | 13 | 13 | — | — |
| `vf04b-photos` | `2026-12-06_133822_vf04b-photos` | 9 | 8 | `POST /api/v1/recette/recettes/{id}/photos` 2251 ms | — |
| `vf05b-nutrition` | `2026-12-06_134029_vf05b-nutrition` | 3 | 2 | — | `PUT /api/v1/recette/nutrition/parametres` |
| `vf06-couts` | `2026-12-06_134033_vf06-couts` | 7 | 7 | — | — |
| `vf07` | `2026-12-06_134241_vf07` | 14 | 13 | `GET /api/v1/menu/cycles/{id}` 180 ms | — |
| `vf08-menus` | `2026-12-06_134450_vf08-menus` | 19 | 19 | — | — |
| `vf09-commandes` | `2026-12-06_134658_vf09-commandes` | 6 | 6 | — | — |
| `vf10-receptions` | `2026-12-06_134910_vf10-receptions` | 2 | 2 | — | — |
| `vf11-inventaire` | `2026-12-06_144550_vf11-inventaire` | 10 | 10 | — | — |
| `vf12-lots-congelation` | `2026-12-06_144757_vf12-lots-congelation` | 5 | 5 | — | — |
| `vf13` | `2026-12-06_143924_vf13` | 11 | 11 | — | — |
| `vf14` | `2026-12-06_135816_vf14` | 5 | 3 | `GET /api/v1/pilotage/alertes` 7852 ms; `POST /api/v1/pilotage/alertes/accuses` 830 ms | — |
| `vf15` | `2026-12-06_140031_vf15` | 3 | 3 | — | — |
| `vf16` | `2026-12-06_140241_vf16` | 11 | 11 | — | — |
| `vf17` | `2026-12-06_144133_vf17` | 5 | 5 | — | — |
| `vf18` | `2026-12-06_144340_vf18` | 4 | 4 | — | — |
| `vf19` | `2026-12-06_140904_vf19` | 3 | 2 | `GET /api/v1/menu/cycles/{id}/recommandations` 1526 ms | — |
| `vf20` | `2026-12-06_141111_vf20` | 4 | 2 | — | `GET /api/v1/menu/cycles/{id}/simulations/comparaison`; `GET /api/v1/menu/cycles/{id}/simulations/{scenarioId}` |
| `vf21` | `2026-12-06_141319_vf21` | 4 | 4 | — | — |
| `vf22` | `2026-12-06_141528_vf22` | 7 | 7 | — | — |
| `vf23` | `2026-12-06_141737_vf23` | 10 | 10 | — | — |
| `vf24` | `2026-12-06_141954_vf24` | 5 | 1 | `GET /api/v1/pilotage/rapports/couts` 5153 ms; `GET /api/v1/pilotage/rapports/couts/evolution` 2493 ms; `GET /api/v1/pilotage/rapports/couts/export.csv` 5236 ms; `GET /api/v1/pilotage/rapports/couts/export.pdf` 4909 ms | — |
| `vf25` | `2026-12-06_142201_vf25` | 1 | 0 | `GET /api/v1/pilotage/tableau-de-bord` 4150 ms | — |
| `vf26` | `2026-12-06_142408_vf26` | 9 | 6 | — | `GET /scim/v2/Users`; `PATCH /scim/v2/Groups/{id}`; `POST /scim/v2/Users` |
| `vf27` | `2026-12-06_142621_vf27` | 7 | 7 | — | — |
| `vf28` | `2026-12-06_142828_vf28` | 8 | 7 | — | `POST /api/v1/integration/avis-livraison` |
| `vf29` | `2026-12-06_143034_vf29` | 4 | 4 | — | — |
| `vf30` | `2026-12-06_143241_vf30` | 11 | 11 | — | — |
| `vf31` | `2026-12-06_143448_vf31` | 5 | 2 | `GET /api/v1/pilotage/anomalies` 2856 ms | `GET /api/v1/pilotage/anomalies/parametres`; `PUT /api/v1/pilotage/anomalies/parametres` |
| `vf32` | `2026-12-06_143655_vf32` | 2 | 2 | — | — |

Défauts des plans corrigés dans VF-34 (rejoués ensuite, désormais verts) : `vf13` et `vf30` partageaient leurs références par un
préprocesseur, exécuté avant l'extraction qu'il devait partager (toutes les écritures de `vf13` en 400) — le partage est
désormais un post-traitement (`partage()`), pour tous les plans, `mt05` compris ; `vf17` et `vf18` lisaient une propriété
posée par le seul plan `vf16` (`dinerVf16`) — ils lisent maintenant le type de repas désigné dans leur propre préparation.
`vf11` et `vf12`, hors budget au premier passage sous une charge du poste de 180 à 220, ont été rejoués et tiennent.

Plans non concluants (le défaut est dans le plan ou le jeu, pas dans la performance ; à reprendre) :
- `vf05b-nutrition` : le jeu « volume » ne désigne aucun catalogue d'unités, et ses unités de denrées ne sont pas des valeurs de
  catalogue ; la désignation de l'unité « gramme » rend 400.
- `vf20` : les scénarios du jeu (`menu/volume.sql`) proposent un mets inconnu ; leur relecture rend 400.
- `vf26` : le quota SCIM par tenant n'était pas relevé pour le tir (`VINAFOOD_SCIM_PAR_TENANT`) : 429.
- `vf28` : l'avis de livraison non signé rend 401 ; le plan attend un autre code.
- `vf31` : les paramètres des anomalies rendent 403 à l'utilisateur de mesure (permission ou second facteur de l'administration).

Hors budget, hors `pilotage` : `GET /api/v1/menu/cycles/{id}/recommandations` (L3 : p95 1,5 s, trois stratégies gloutonnes
calculées à la lecture) ; `POST /api/v1/tarification/listes-prix` au plafond de 5 000 lignes rejetées (T1 : 2,5 s) et
`POST /api/v1/recette/recettes/{id}/photos` (T1 : 2,3 s, décodage et réencodage d'un JPEG de 3,8 Mio) — deux calculs de masse
qu'ENF-12 demande asynchrones ; `GET /api/v1/menu/cycles/{id}` (L1 : 180 ms pour 150) sous un poste saturé.

## 8. Écarts et points ouverts

- Poste partagé et saturé : refaire le tir sur la préproduction AWS (API et base dimensionnées, générateur sur une autre machine),
  depuis ca-central-1 puis depuis un point éloigné.
- Lectures `pilotage` hors budget T1 : corrigées par VF-34b (§9, ADR 0163) ; la cible globale des lectures (p95 < 300 ms) reste
  non tenue à cause du tableau de bord et du rapport de coûts, dont des termes restent proportionnels au nombre de sites.
- Jeu « volume » sans comptes par rôle : les populations autres que fournisseur et gérant n'exercent pas leur portée réelle.
- Plans non concluants `vf05b-nutrition`, `vf20`, `vf26`, `vf28`, `vf31` (§7) : jeu « volume » ou attente du plan à corriger.
- Calculs de masse synchrones (chargement de 5 000 lignes, photo, recommandations) : à rendre asynchrones (ENF-12).
- Compression HTTP et `If-None-Match` sur les références : non activés (§6).

## 9. Correction VF-34b

[ADR 0163](../adr/0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) applique les pistes 1 à 3 du §5 :

- les ports publiés consommés par `pilotage` lisent **tous les sites en une requête par source** (inventaire : lots,
  congélations, positions, comptes et état ; surplus ; portions servies ; saisies tracées ; présences réelles), bornes gardées
  par site ;
- chaque lecture composée (alertes, anomalies, tableau de bord, rapport de coûts, export et évolution) s'exécute dans **une
  transaction en lecture seule** que les ports rejoignent ; le tenant reste posé par chaque port et la RLS reste forcée ;
- les libellés des types de repas sont **lus une fois par détection** d'anomalies.

### Un utilisateur (même méthode qu'au §5)

| Lecture | Instructions SQL avant → après | Transactions avant → après | Temps avant → après |
|---|---:|---:|---|
| `GET /api/v1/pilotage/alertes` | 2 353 → 85 | 568 → 7 | 2,95 à 4,12 s → 0,69 à 0,85 s |
| `GET /api/v1/pilotage/tableau-de-bord?profil=GESTIONNAIRE` | ≈ 1 820 → ≈ 690 | ≈ 410 → 7 | 2,34 à 2,70 s → 1,01 à 1,82 s |
| `GET /api/v1/pilotage/anomalies` | ≈ 1 400 → 54 | ≈ 350 → 7 | 1,54 à 1,95 s → 0,35 à 0,60 s |
| `GET /api/v1/pilotage/rapports/couts` (axe site) | ≈ 310 → 168 | ≈ 77 → 7 | 0,26 à 0,52 s → 0,25 à 0,37 s |

Les comptes « avant » de ce tableau, repris sur `develop` juste avant la correction, diffèrent de ceux du §5, pris plus tôt sur
la même base ; seule la comparaison avant/après de ce tableau vaut. Charge du poste : 47,9 avant, 17,7 après (moyenne sur 1 min).

Ce qui reste proportionnel au nombre de sites : au tableau de bord, 22 × ≈ 14 requêtes (présences prévues lues par
`PrevisionsPubliees`, coûts de l'indicateur financier) ; au rapport de coûts, une lecture de coûts par site. Ces lectures
partagent désormais la transaction unique ; elles sont la prochaine cible, avant le calcul asynchrone matérialisé (ADR 0163).

### Tir court à 50 utilisateurs (`vf34-charge 50 300`)

Détail : [`perf/rapports/2026-12-06_vf34b/verdict.md`](../../perf/rapports/2026-12-06_vf34b/verdict.md). 2 416 échantillons,
0 erreur, poste à 11,5 à 19,1 de charge.

| Opération (T1, 2 s) | p95 VF-34 | p95 VF-34b | Statut |
|---|---:|---:|---|
| `GET /api/v1/pilotage/alertes` | 7 017 ms | 577 ms | Tenu |
| `GET /api/v1/pilotage/anomalies` | 4 063 ms | 640 ms | Tenu |
| `GET /api/v1/pilotage/tableau-de-bord` | 4 784 ms | 1 179 ms | Tenu |
| `GET /api/v1/pilotage/rapports/couts` | 5 031 ms | 1 303 ms | Tenu |
| Lectures, toutes (cible ENF-12 < 300 ms) | 1 183 ms | 483 ms (222 ms hors `pilotage`) | **Non tenue** |
| Écritures (cible < 800 ms) | 227 ms | 157 ms | Tenue |

Le tir est court (300 s) et pris sous une charge du poste plus faible que celui de VF-34 : le tir de recette complet (50 puis
100 utilisateurs, 720 s) se rejoue en fin de série.

## 10. Suite VF-81 : présences prévues et coûts lus pour tous les sites

[VF-81](../stories/VF-81.md) retire les deux termes que le §9 laissait proportionnels au nombre de sites :

| Lecture (instructions préparées par Hibernate, dans une transaction en lecture seule) | 1 site | 3 sites | 22 sites |
|---|---:|---:|---:|
| Présences prévues du tableau de bord, avant → après | 8 → 8 | 22 → 8 | 155 → 8 |
| Une lecture de coûts du rapport, avant → après | 15 → 13 | 28 → 13 | non mesuré |

Mesures d'essai d'intégration (PostgreSQL 17, Testcontainers), sans tir JMeter : le tir de recette complet `vf34-charge` n'a pas été
rejoué (poste partagé et chargé). Le calcul asynchrone matérialisé (ADR 0163, option 4) reste différé faute de mesure qui l'exige.

