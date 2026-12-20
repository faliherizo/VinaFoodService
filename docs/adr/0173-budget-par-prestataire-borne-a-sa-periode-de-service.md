# ADR 0173 — Changement de prestataire : un budget par prestataire, borné à sa période de service, écritures attribuées par date

- **Statut :** Accepté (hypothèse de travail, Q-34 ouverte) · **Date :** 2026-12-19 · **Story :** VF-45 · **Exigences :** EF-51,
  EF-52, EF-53, ENF-24
- **Amende :** [ADR 0159](0159-budgets-par-site-revisions-approuvees-et-seuils-du-tenant.md) (unicité d'un budget par site et
  exercice)

## Contexte

Un budget est unique par site et exercice (`budget_site_exercice_uk`), et il garde le prestataire de sa saisie. Les affectations
des prestataires aux sites sont pourtant datées (VF-01b) : un prestataire peut quitter un site le 15 juin et être remplacé le 16.

Dans ce cas :
- le nouveau prestataire ne peut pas recevoir de budget ;
- sa vue prestataire (EF-53) montre le budget de l'ancien ;
- les écritures de toute l'année s'imputent au même budget.

La question Q-34 (changement possible ? répartition du budget et des coûts ?) reste sans réponse.

## Options

1. **Changer le prestataire du budget par une révision.** Écarté : l'historique se perd, et l'ancien prestataire voit le budget
   et les coûts de son successeur, ou l'inverse (fuite entre organisations, ENF-24).
2. **Répartir un budget unique au prorata des jours de service.** Écarté : le donneur d'ordre négocie un montant par contrat, pas
   par jour ; un prorata ne correspond à aucune décision réelle.
3. **Un budget par site, exercice et prestataire, borné à sa période de service.** Retenu.

## Décision

- **Unicité** : un budget est unique par site, exercice et prestataire. La contrainte devient `(locataire_id, site_id, exercice,
  prestataire_id)`.
- **Période de service** : chaque budget porte un intervalle `du` / `au` inclus dans l'exercice.
  - Sans borne saisie, c'est la période d'affectation datée du prestataire au site, ramenée à l'exercice (la fin d'une
    affectation est le premier jour non servi) ; une seule borne saisie prend l'autre dans l'exercice.
  - Une période inversée ou débordant de l'exercice est refusée sur `du` (`finance.budget.periode-invalide`).
  - Le prestataire doit avoir desservi le site au moins un jour de la période (`finance.budget.prestataire-non-affecte`).
  - Deux budgets d'un même site et exercice ne se chevauchent pas (`finance.budget.periodes-chevauchantes`).
  - Les budgets existants couvrent l'exercice entier : la migration remplit leur période.
- **Montants mensuels** :
  - un mois hors de la période doit valoir 0 (`finance.budget.mois-hors-periode`) ;
  - le budget au jour d'un mois partiellement couvert est réparti sur les jours de la période dans ce mois, et non sur tous les
    jours du mois.
- **Attribution des écritures** : chaque écriture est attribuée au budget du site dont la période couvre sa date d'imputation.
  - Une écriture hors de toute période reste visible dans le site, sous « non attribuée », facteur publié.
  - Aucune écriture n'est déplacée : l'attribution se calcule à la lecture.
- **Lectures** :
  - la consommation d'un site additionne ses budgets ;
  - la consommation d'un budget ne prend que ses écritures ;
  - un prestataire ne voit que ses propres budgets, ses écritures et son prévisionnel, y compris dans un site qu'il a quitté,
    pour la période où il le desservait.
- **Rapports de coûts (VF-24)** : les coûts sont attribués au prestataire affecté à la date de chaque fait. Cela remplace
  « le dernier prestataire de la période ». Une période qui chevauche un changement est donc découpée en deux lignes.

## Mise en œuvre (VF-45)

- **Domaine** : `PeriodeService` (bornes, recouvrement, jours d'un mois), `MontantsServis` (montants approuvés et période),
  `RepartitionBudget.pour(exercice, periode, du, au)` et `horsPeriode` ; `Budget.Affectation` porte la période et refuse un mois
  hors période à la saisie comme à la révision.
- **Organisation** : le port `PrestatairesSites` publie les affectations datées d'un intervalle (`AffectationPrestataireVue`) ;
  la finance les lit par `PrestatairesFinance.affectations`.
- **Persistance** : `finance.budget` reçoit `periode_du` et `periode_au` (non nulles, contrôle d'inclusion dans l'exercice) ;
  l'unicité devient `(locataire_id, site_id, exercice, prestataire_id)`. Le non-chevauchement est contrôlé par l'application
  avant l'insertion, sans contrainte d'exclusion en base : deux saisies simultanées de prestataires différents pourraient
  passer. Le risque est accepté (saisies rares, faites par une seule personne du donneur d'ordre) ; une contrainte
  `EXCLUDE USING gist` le fermerait.
- **Lecture** : la consommation lit en une requête agrégée les cumuls par site et par jour (`cumulsParSiteEtJour`), puis
  attribue chaque jour au budget qui le couvre (`AttributionEcritures`). Chaque site publie la part de chaque budget
  (`parts`) et le non attribué (`nonAttribueRealise`, `nonAttribueEngage`). Filtrée par prestataire, la consommation ne compte
  que ses budgets et les jours de leurs périodes ; le non attribué n'y est pas publié.
- **Publication au pilotage** : une consommation par site, somme de ses budgets approuvés ; le budget nommé est celui dont
  la période couvre le jour, sinon le dernier.
- **Import comptable** : le budget reçu est celui du prestataire qui dessert le site au jour ; sa période est la période
  d'affectation.
- **Non livré dans VF-45** :
  - la **portée** d'un utilisateur prestataire reste celle des sites où il est affecté au jour (ADR 0101) : il ne voit plus un
    site quitté. L'étendre à ses budgets passés demande une portée datée, au socle. La portée ne publie pas non plus le
    prestataire rattaché : sur un site partagé de sa portée, il voit encore la part de son prédécesseur, comme il voyait avant
    le budget unique du site ;
  - les **rapports de coûts (VF-24)** attribuent encore une période au dernier prestataire : le découpage par date de fait
    reste à faire dans le pilotage.

## Conséquences

- Positives :
  - le contrat de chaque prestataire a son budget et son écart propres ;
  - l'isolation entre organisations tient aussi dans le temps ;
  - un site à prestataire unique se comporte exactement comme avant.
- Négatives :
  - la consommation coûte une lecture de plus (les périodes des budgets du site). Les budgets étant peu nombreux par site, le
    budget de temps de l'API est inchangé, et le plan JMeter le vérifie ;
  - les écritures datées hors de toute période apparaissent sous « non attribuée ». Cette rubrique sert de signal : un trou entre
    deux contrats doit être corrigé par la période des budgets.
- **Si le client répond autrement** :
  - répartition au prorata : un calcul de la période et des montants, la structure ne change pas ;
  - aucun changement en cours d'exercice : chaque budget garde l'exercice entier.
