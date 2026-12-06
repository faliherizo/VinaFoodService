# ADR 0163 — Lectures composées du pilotage : une lecture par source pour tous les sites, une transaction en lecture seule, références mémoïsées

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-34b](../stories/VF-34b.md) · **Exigence :** ENF-12
- **Amende :** [ADR 0149](0149-alertes-metier-calculees-a-la-lecture-registre-de-sources.md) (sources d'alertes interrogées site
  par site), [ADR 0155](0155-anomalies-de-saisie-calculees-a-la-lecture-registre-de-detecteurs.md) (détecteurs rejoués site par
  site) · **Précise :** [ADR 0050](0050-lecture-composee-bornee.md) (bornes d'une lecture composée)

## Contexte

Le tir de charge VF-34 a mis ENF-12 en échec : à 50 utilisateurs, les quatre lectures composées de `pilotage` dépassent leur
budget T1 de 2 s au p95 (alertes 7,0 s, rapport de coûts 5,0 s, tableau de bord 4,8 s, anomalies 4,1 s). Le diagnostic
([rapport ENF-12, §5](../performance/rapport-tir-charge-enf12.md)) est structurel :

- `CalculAlertes` interroge chaque source pour chaque site (8 sources × 22 sites) et la source « anomalies » rejoue les cinq
  détecteurs par site ;
- chaque port publié ouvre sa propre transaction en lecture seule (`BEGIN`, `set_config` du tenant, requête, `COMMIT`) ;
- les libellés des types de repas sont relus à chaque détecteur et à chaque site.

À un utilisateur, une page d'alertes coûte ≈ 2 350 instructions SQL et 568 transactions ; la base ne travaille que 10 à 15 % du
temps. Le coût croît linéairement avec le nombre de sites, alors que la cible est un tenant de 200 sites.

## Options

1. **Lecture multi-sites par source** : les ports publiés consommés par `pilotage` acceptent l'ensemble des sites lisibles et
   rendent leurs lignes en une requête par source, regroupées ensuite par site.
2. **Une transaction en lecture seule par lecture composée**, que les ports rejoignent (propagation `REQUIRED`).
3. **Mémoïsation des références pour la durée de la requête.**
4. **Calcul asynchrone matérialisé** : alertes et anomalies recalculées à chaque événement métier ou à intervalle court,
   stockées par site, lues en une page.
5. Cache applicatif partagé (Caffeine, Redis) des résultats de lecture, avec durée de vie.
6. Parallélisme des sources (un fil par source ou par site).

## Décision

**1, 2 et 3.** L'option 4 reste l'étape suivante, à ouvrir si un tenant de 200 sites dépasse le budget. 5 et 6 sont écartées.

### 1. Une lecture par source pour tous les sites

Chaque port publié consommé par une lecture composée reçoit l'**ensemble des sites** et rend `Map<site, List<…>>` :

| Module source | Port publié | Méthode multi-sites |
|---|---|---|
| `inventaire` | `SurveillanceInventairePubliee` | `lotsAEcheance`, `congelationsAEcheance`, `positions` (ensemble de sites) |
| `inventaire` | `InventairesPublies.etats` | positions et derniers comptages lus en deux requêtes pour tous les sites |
| `production` | `SurplusPublies` | `utilisablesDesSites` |
| `production` | `PortionsServiesPubliees` | `serviesDesSites` (`DemandeSites`) |
| `audit` | `SaisiesPubliees` | `saisies` (`Fenetre` porte un ensemble de sites) |
| `prevision` | `PresencesReellesPubliees` | `presencesReelles` (ensemble de sites) |

- **Portée** : la méthode est ajoutée au port du module source, côté application et infrastructure ; son domaine n'est pas
  touché. `pilotage` ne lit toujours un autre module que par ses `application.port` et `application.vue`. Les sites demandés
  restent ceux de la portée d'organisation de l'acteur (ADR 0101), filtrés avant l'appel.
- **SQL** : `site_id IN (:sites)` ; quand la source est bornée par site, `ROW_NUMBER() OVER (PARTITION BY site_id …)` garde la
  borne par site.
- **Bornes** : elles s'entendent **par site**, comme avant (`@LectureComposeeBornee`, ADR 0050). Un dépassement est détecté en
  lisant au plus `borne × sites + 1` lignes puis en contrôlant chaque groupe, et il est refusé explicitement.
- **Anciennes méthodes** : les méthodes mono-site qui n'avaient plus d'autre appelant sont retirées ; celles qui en ont un
  (inventaire d'un site, écrans du module source) sont gardées.
- **Côté `pilotage`** : les sources d'alertes (`Source…`) et les détecteurs d'anomalies reçoivent la liste des sites examinés et
  rendent leurs alertes ou anomalies pour tous en un appel. `CalculAlertes` et `CalculAnomalies` appellent chaque source une fois.

### 2. Une transaction en lecture seule par lecture composée

- Port applicatif `pilotage.application.port.LectureUniquePilotage` (`<T> T lire(Supplier<T>)`), implémenté dans l'infrastructure
  par un `TransactionTemplate` en lecture seule, propagation `REQUIRED`. L'application reste libre de toute annotation Spring.
- Enveloppent leur calcul : alertes, anomalies, tableau de bord, rapport de coûts, export et évolution du rapport. La mise en forme
  d'un export (CSV, PDF) se fait hors transaction.
- **Tenant et RLS** : chaque adaptateur appelle `PorteeLocataire.appliquer` (`set_config('app.locataire_id', …, true)`), local à
  la transaction. Dans une transaction partagée, le réglage est réécrit avec la même valeur. Le tenant vient toujours du jeton
  et la RLS reste forcée.
- **Rollback systématique** : la transaction est toujours annulée en fin de lecture (`setRollbackOnly`). Une source en échec
  marque la transaction « rollback-only » ; sans cette annulation voulue, le `COMMIT` final lèverait
  `UnexpectedRollbackException` et éteindrait toute la lecture. Une lecture n'écrit rien : l'annulation ne perd rien.

### 3. Références mémoïsées pour la durée d'une détection

`ReferencesDetection` lit paresseusement les libellés des types de repas une seule fois par calcul d'anomalies. Le mémo est créé
à chaque requête pour un seul tenant, et n'est ni statique ni partagé. Les désignations de denrées sont lues une fois par source,
pour tous les sites, dans l'adaptateur de l'inventaire.

## Conséquences

- **Positives**
  - Le nombre de requêtes d'une lecture composée ne dépend plus du nombre de sites pour l'inventaire, les surplus, les portions,
    les pertes, les saisies et les présences.
  - Une seule transaction et une seule connexion par lecture composée.
  - Mesures avant/après : [rapport ENF-12, « Correction VF-34b »](../performance/rapport-tir-charge-enf12.md).
- **Négatives et limites**
  - **Granularité de l'échec** : une source en échec perd désormais tous ses sites, et non un seul. Elle reste annoncée
    indisponible sans éteindre les autres (ADR 0149, 0155).
  - **Erreur SQL partagée** : dans PostgreSQL, une erreur SQL interrompt toute la transaction. Les sources lues après elle
    échouent aussi. Une erreur SQL de lecture est un défaut, pas un cas métier ; une erreur métier (borne dépassée) est levée par
    l'application, sans erreur SQL, et ne touche que sa source.
  - **Bornes** : une requête rend au plus `borne × sites` lignes, soit 200 sites × 100 lots = 20 000 lignes au pire pour les
    échéances. La mémoire de la lecture croît avec les sites, et non plus le nombre d'allers-retours.
  - **Rôles des auteurs** des anomalies : lus sur l'union des sites, en une lecture bornée à 500. Au-delà, les rôles sont tus,
    comme avant.
  - **Termes encore linéaires** :
    - présences prévues du tableau de bord (`PrevisionsPubliees`, ≈ 20 requêtes par site, ADR 0141) ;
    - coûts du rapport (une lecture de coûts par site, ADR 0128).
    Ils ne coûtent plus de transaction par appel. Ils sont la prochaine cible avant le calcul asynchrone.
- **Étape suivante (option 4)** : si le tir de recette sur un tenant de 200 sites dépasse le budget, les alertes et anomalies
  seront calculées à chaque événement métier publié, matérialisées par site, puis lues en une page ; l'état d'accusé et de
  traitement restera lu à la volée.

## Options écartées

- **5. Cache partagé de résultats** : il donne des alertes périmées (une alerte accusée réapparaît), demande une invalidation par
  événement de chaque module et risque une fuite entre tenants si la clé est mal formée. La mémoïsation de portée requête suffit
  pour les références.
- **6. Parallélisme** : il multiplie les connexions par requête (pool épuisé sous charge), perd la transaction unique et la RLS
  par connexion, et ne réduit pas le travail.
- **4 dès maintenant** : il faut des tables matérialisées, des abonnés dans chaque module source et une reprise ; c'est
  disproportionné tant que 1 à 3 tiennent le budget à la taille mesurée.
