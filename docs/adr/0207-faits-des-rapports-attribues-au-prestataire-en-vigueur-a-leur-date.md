# ADR 0207 — Faits des rapports attribués au prestataire en vigueur à leur date : tranches de prestataire, part du prestataire

- **Statut :** Accepté (hypothèse de travail, Q-34 ouverte) · **Date :** 2026-12-25 · **Story :** [VF-98](../stories/VF-98.md) ·
  **Exigences :** EF-14, EF-50, ENF-12, ENF-24
- **Amende, sans les réécrire :** [ADR 0128](0128-rapports-de-couts-calcules-a-la-lecture-attribution-sequentielle.md) (axe
  « prestataire » : plus celui du jour de référence), [ADR 0173](0173-budget-par-prestataire-borne-a-sa-periode-de-service.md)
  (« Non livré dans VF-45 » : le découpage des rapports est livré), [ADR 0179](0179-rapports-comptables-par-registre-et-presences-prevues.md)
  (contrat d'un calcul comptable inscrit : une tranche au lieu des deux périodes)
- **S'appuie sur :** [ADR 0195](0195-portee-publie-le-prestataire-rattache-part-du-budget.md) et
  [ADR 0201](0201-donneur-d-ordre-rattache-positivement-appartenance-datee.md) (part résolue côté serveur, rattachement positif),
  [ADR 0163](0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) (une lecture par source pour tous les sites)

## Contexte

Le rapport consolidé par prestataire prend, pour chaque site, le prestataire affecté au **jour de référence** de la période
affichée (`AssemblageRapport`) : une période partagée par deux prestataires va entière au dernier. L'ADR 0173 a décidé que les
coûts sont attribués au prestataire affecté à la date de chaque fait, sans le livrer. Par ailleurs, sur un site partagé, une
personne du prestataire B lit dans tous les rapports les faits des jours desservis par A (ENF-24), ce que la finance ne permet plus
depuis l'ADR 0195.

Les faits sont lus agrégés sur une période par des ports publiés de cinq modules (production, approvisionnement, inventaire,
prévision, coût) ; VF-81 et VF-87 ont groupé et borné ces lectures. Lire par jour multiplierait les agrégats par 30 à 366 et
dépasserait la borne de 20 000 agrégats d'un rapport annuel ; `approvisionnement` n'est d'ailleurs pas modifiable ici (VF-92).

## Options

1. **Agrégats par jour** pour les sites partagés (regroupement conditionnel) : une requête de plus par source, mais des milliers
   d'agrégats pour un site partagé sur un an, et une modification de chaque port publié (dont celui de l'approvisionnement).
2. **Coupures passées en paramètre** et segment calculé en base : impossible en JPQL au texte fixe sans table de jointure d'un
   autre module.
3. **Tranches de prestataire** : découper chaque période, site par site, aux débuts et fins d'affectation ; regrouper les sites
   qui partagent un même intervalle ; lire chaque tranche par les ports existants, groupés, inchangés.

## Décision

**Option 3.**

- **Tranches** (domaine, `AffectationsPrestataires.tranches`) : pour chaque site, la période est coupée à chaque début et à chaque
  fin (premier jour non servi) d'affectation qu'elle contient ; les jours contigus d'un même prestataire (ou sans prestataire) sont
  fusionnés ; les sites qui ont le même intervalle forment une tranche, qui porte le prestataire de chacun. Deux affectations qui se
  chevauchent : celle qui a commencé le plus tard l'emporte.
- **Lecture** : les affectations de l'intervalle couvrant les deux périodes sont lues **une fois** (`PrestatairesSites.affectations`,
  port publié par `organisation` depuis VF-45, borné). Chaque tranche est lue par les requêtes groupées existantes, avec ses sites et
  ses jours. Les affectations sont lues en une fois, bornées à 200 ; une lecture qui atteint la borne refuse le rapport (422) au
  lieu de le tronquer. Au plus **48 tranches par période** (une par semaine de l'année, au-delà de tout changement de contrat
  réaliste) ; au-delà, 422 `pilotage.rapport.trop-vaste`, jamais tronqué.
- **Quand** : l'attribution n'a lieu que si l'axe est `PRESTATAIRE` ou si la part de la personne n'est pas le site entier. Sinon, une
  seule tranche par période, sans attribution, ni lecture des affectations : les lectures et leurs plans sont ceux de VF-81/VF-87.
- **Date d'un fait** : jour de la portion servie, de la perte, de la livraison reçue, de la consommation et des présences ; pour la
  valeur de l'inventaire, un stock, le jour de référence de la période (seule la tranche qui le contient est lue).
- **Coût servi** : le coût de revient reste celui du jour de référence de la **période entière** (ADR 0128) ; seules les portions se
  découpent. Les deux prestataires d'un mois ont donc le même coût par portion pour un même mets, et leurs lignes somment le total.
- **Part du prestataire** : le pilotage lit la part par `PartBudgetUtilisateur` (commun, ADR 0195), résolue par le serveur à chaque
  requête. `SiteEntier` (donneur d'ordre) : toutes les tranches ; `DuPrestataire(p)` : seulement les jours où `p` dessert le site —
  les autres tranches ne sont **pas lues** ; `Aucune` : aucun fait. La règle vaut pour le rapport, son export, l'évolution et les
  indicateurs de coût du tableau de bord, qui partagent `CalculRapport`.
- **Contrat d'un calcul comptable** (amende ADR 0179) : `CalculFaits` reçoit une tranche (`LectureTranche` : jours de la tranche,
  jour de référence de la période, sites, période A ou B) et rend ses faits ; `CalculRapport` parcourt les tranches et attribue.
- **Facteur publié** : `explication.tranches`, nombre de tranches lues avec attribution (0 sans attribution).

## Conséquences

- (+) EF-14 servie au sens de l'ADR 0173 : un mois partagé donne deux lignes, qui somment le total ; « Sans prestataire » pour les
  jours non desservis.
- (+) ENF-24 : sur un site partagé, une personne d'un prestataire ne lit que les faits de ses jours, dans tous les rapports et
  indicateurs de coût ; la règle est au calcul, pas à l'écran.
- (+) Aucun port publié n'est modifié pour l'attribution ; un nouveau rapport comptable l'hérite en lisant sa tranche.
- (−) Une requête de plus par source et par tranche : un rapport annuel d'un tenant où chaque site a changé de prestataire à une
  date différente peut atteindre 48 tranches, puis 422. La mesure JMeter `vf98` le suit.
- (−) Le coût par portion d'un prestataire sortant reste celui du jour de référence de la période (prix du successeur s'ils ont
  changé entre-temps) : convention de l'ADR 0128, consignée.
- (−) Les indicateurs de coût du tableau de bord d'un prestataire changent sur un site partagé (sa part seulement) : c'est l'effet
  voulu, mais il est visible.
- (−) La portée reste celle du jour (ADR 0195, 0201) : un prestataire ne voit pas un site **quitté**, même pour ses jours passés.
- **Si le client répond autrement (Q-34)** : attribution « au dernier prestataire de la période » — une seule tranche par période et
  le prestataire de son dernier jour ; prestataire qui voit tout le site partagé — part `SiteEntier` pour les rapports seulement.
