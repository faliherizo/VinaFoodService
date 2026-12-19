# ADR 0167 — Exclusion effective des données, contrôles de cohérence par registre et seuils des anomalies à l'écran

- **Statut :** Accepté · **Date :** 2026-12-19 · **Story :** [VF-39](../stories/VF-39.md) · **Exigences :** EF-63 (contrôles de
  cohérence, anomalies), EF-62 (traçabilité), ENF-12 (lectures composées bornées)
- **Précise :** [ADR 0155](0155-anomalies-de-saisie-calculees-a-la-lecture-registre-de-detecteurs.md) (anomalies calculées à la
  lecture, registre de détecteurs), [ADR 0163](0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) (une
  lecture par source pour tous les sites), [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés)

## Contexte

VF-31 a livré le traitement « Exclure des calculs » d'une anomalie : la décision était consignée, mais **aucun calcul ne la
lisait**. Une présence aberrante exclue continuait de tirer la prévision des présences ; une production exclue gonflait la
popularité, les portions par convive et le coût des portions servies. VF-31 n'avait aussi que quatre détecteurs, alors qu'EF-63
demande des contrôles de cohérence entre données (servi et produit, pertes et stock, réception et commande, prix, période close),
et les seuils de détection, réglables par API, n'avaient pas d'écran.

Contraintes :

- **Isolation des modules** : `prevision`, `production` et `pilotage` ne lisent pas les tables les uns des autres. Or `pilotage`
  dépend déjà de `prevision` (présences prévues), de `production`, d'`inventaire` et d'`approvisionnement` : un port de
  `pilotage` consommé par `prevision` créerait un cycle, refusé par ArchUnit.
- **Aucune référence figée** (ADR 0005) : tolérances et délais sont des données du tenant, versionnées.
- **Registre** (ADR 0155) : un détecteur s'ajoute sans modifier un `switch`.
- **Lectures bornées et multi-sites** (ADR 0163) : chaque nouvelle source est lue une fois pour tous les sites.

## Options

1. **Port `DonneesExclues` dans le noyau partagé `commun`, implanté par `pilotage`** ; chaque calcul consommateur écarte les
   repas exclus et publie un facteur `EXCLUSIONS`.
2. Événement de domaine « donnée exclue » publié par `pilotage`, projeté dans une table de chaque module consommateur : découplé,
   mais quatre projections à tenir à jour, à rejouer et à détruire avec le tenant, pour une donnée déjà lisible à la source.
3. Corriger la donnée elle-même (marquer la présence ou la production « exclue » dans son module) : `pilotage` écrirait dans les
   tables d'autres modules, et l'historique des saisies (EF-62) perdrait la valeur saisie.
4. Port dans `pilotage` consommé par `prevision` : cycle de dépendances entre modules.

Pour les contrôles de cohérence :

- **a. Un détecteur par contrôle, lisant chacun sa source par un port de lecture publié multi-sites** du module propriétaire
  (`BilansMetsPublies`, `PertesStockPubliees`, `ArticlesRecusPublies`), traduit par un port anticorruption de `pilotage`.
- b. Une vue SQL transverse dans `pilotage` : briserait l'isolation des modules.

## Décision

**Options 1 et a.**

### Exclusion effective

- `commun.application.port.DonneesExclues` rend, pour un tenant, des sites (≤ 200) et une période (< 1 100 jours), les repas
  dont la **dernière** décision sur une anomalie de présence ou de production est `EXCLUE` (≤ 20 000 ; au-delà, refus explicite).
  Annoté `@LectureComposeeBornee`. Une décision plus récente (justifiée, prise en charge) lève l'exclusion.
- L'adaptateur de `pilotage` lit `pilotage.traitement_anomalie` (`DISTINCT ON (cle)`, index
  `traitement_anomalie_site_ix`) et applique la portée d'organisation de l'utilisateur.
- Consommateurs :

  | Calcul | Ce qui est écarté | Facteur publié |
  |---|---|---|
  | Prévision des présences (historique) | présences réelles exclues | `EXCLUSIONS` (nombre de repas écartés, effet 0) |
  | Popularité | portions servies d'un repas dont la production est exclue | `EXCLUSIONS` (nombre de repas) |
  | Quantités recommandées (consommation observée) | jours dont la présence ou la production est exclue | `EXCLUSIONS` (non retenu, nombre) |
  | Rapport de coûts « portions servies » | portions servies d'un repas dont la production est exclue | lacune `repasExclus` à l'explication et à l'export |

  La donnée reste saisie et visible (constat d'un jour passé, journal des saisies) : seule son entrée dans les calculs cesse.

### Contrôles de cohérence

Cinq types s'ajoutent au catalogue fermé `TypeAnomalie`, chacun avec sa borne et sa valeur par défaut, activables et réglables
par le tenant :

| Type | Règle | Seuil (défaut) | Source |
|---|---|---|---|
| `SERVI_SUPERIEUR_PRODUIT` | servies + surplus + pertes d'un mets > produites × (1 + tolérance) | 0 à 50 % (0) | `production.BilansMetsPublies` |
| `PERTE_SUPERIEURE_STOCK` | une perte > stock disponible juste avant elle × (1 + tolérance) | 0 à 50 % (0) | `inventaire.PertesStockPubliees` |
| `RECEPTION_SUPERIEURE_COMMANDE` | quantité livrée > commandée × (1 + tolérance), sans substitution | 0 à 100 % (5) | `approvisionnement.ArticlesRecusPublies` |
| `PRIX_RECU_HORS_INTERVALLE` | prix reçu hors [convenu × (1 − t), convenu × (1 + t)] | 1 à 100 % (10) | idem |
| `MODIFICATION_APRES_CLOTURE` | saisie faite après la clôture de sa période (fin du mois + N jours) | 0 à 60 jours (5) | journal des saisies |

Gravité : critique au-delà de trois fois la tolérance (ou 30 % sans tolérance), avertissement en deçà ; avertissement pour une
modification après clôture. Chaque anomalie publie ses facteurs (valeurs comparées, écart, tolérance).

### Écran

Onglet « Seuils des anomalies » (`/administration/anomalies/seuils`) des journaux et anomalies (maquette 24), sous
`pilotage.anomalies.configurer` : activation, seuil et fenêtre de chaque type, bornes affichées, `If-Match`, erreurs par champ,
conflit de version rechargeable. Aucune route d'API nouvelle.

### Destruction et portabilité

`locataire.detruire_tenant` et l'export de portabilité parcourent toutes les tables portant `locataire_id` : les traces de saisie,
les traitements et les paramètres des anomalies y sont repris sans changement ; un essai d'intégration le garantit.

## Conséquences

- **Positives** : une exclusion produit enfin son effet, expliqué à l'utilisateur ; les contrôles s'ajoutent par registre, chacun
  par une lecture publiée multi-sites ; aucun module ne lit les tables d'un autre ; pas de cycle.
- **Négatives** : `commun` porte un port de lecture métier (comme `RolesActeurs`) ; chaque calcul consommateur fait une lecture de
  plus (une requête indexée, bornée) ; le rapport de coûts n'écarte que les repas dont la **production** est exclue (une présence
  exclue n'y entre pas).
- **Neutres** : les nouveaux types sont actifs par défaut, avec des tolérances permissives ; un jeu de démonstration peut faire
  apparaître de nouvelles anomalies.
- **À confirmer avec le client** : la définition de la clôture de période (mois civil et délai, en l'absence d'une clôture
  comptable dans la solution), le prix reçu de référence (prix de substitution à la réception, faute de prix facturé par ligne de
  réception), l'unité de la perte comparée au stock (unité principale de la denrée).
