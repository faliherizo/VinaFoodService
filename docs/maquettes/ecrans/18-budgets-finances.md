# 18 — Budgets et information financière

| | |
|---|---|
| Exigences | EF-51 (information du conseiller), EF-52 (budget et prévisionnel du prestataire), EF-53 (par site et consolidée, fréquences), EF-56 (intégration financière) |
| Stories | VF-22 (budgets, engagements, comptes à payer, vue du prestataire), VF-27 (connecteur financier) |
| Rôles | Conseiller : **E** ; gestion de contrats : **L** ; gérant prestataire : **L (la sienne)** |
| Route | `/finances/budgets` |
| Maquette | [portable](../svg/18-budgets-finances-portable.svg) |

![Budgets et information financière](../svg/18-budgets-finances-portable.svg)

## Contenu

- Sous-titre : exercice et **fraîcheur des données comptables** (date du dernier échange avec le connecteur financier).
- Filtres : exercice, site, prestataire, fréquence (hebdomadaire, bimensuelle, par quart, annuelle : fréquences du tenant).
- Indicateurs : budget annuel, réel à ce jour (et part de l'année écoulée), engagements, comptes à payer.
- Graphique « Prévisionnel hebdomadaire et réel » : barres appariées, **pleines** pour le prévisionnel et **en contour** pour
  le réel, valeur écrite au-dessus de chaque barre ; « Afficher en tableau ».
- Tableau par site : prestataire, budget, réel, engagé, à payer, écart (pastille écrite).
- **Vue du prestataire** : même écran limité à son organisation et à ses sites (portée, ADR 0101) ; le filtre « Prestataire »
  disparaît ; son prévisionnel hebdomadaire est modifiable par lui (EF-52).

## États

Connecteur en retard : bandeau « Attention : données comptables du 2026-11-25 ; l'échange suivant a échoué ». Exercice sans
budget : « Aucun budget saisi pour 2027. Saisir le budget ».

## Accessibilité propre

Le graphique a son tableau équivalent ; la distinction prévisionnel / réel tient à la forme et à la légende écrite, pas à la
couleur.

## Responsive

390 px : graphique remplacé par défaut par le tableau (le graphique reste accessible par un bouton) ; indicateurs empilés.

## Annotations

1. Fréquences de consolidation du tenant (EF-53).

## Écarts à VF-22 (justifiés)

- **Onglets** « Par site », « Par période », « Budgets », « Comptes à payer » et « Journal » : EF-51 demande de suivre les
  engagements, les comptes à payer et les débours, pas seulement leurs totaux ; chaque montant d'un site se retrace jusqu'à son
  écriture (ADR 0160), et le tableau par période sert la consolidation selon la fréquence choisie (EF-53).
- **Boutons « Saisir le budget » et « Seuils d'alerte »**, et modales de révision, d'approbation et de débours : la maquette
  supposait les budgets saisis et les seuils fixés ; aucune autre story ne les crée. La révision est approuvée par une autre
  personne que son auteur (ADR 0159).
- **Fréquences du domaine** (hebdomadaire, bimensuelle, mensuelle, trimestrielle, annuelle), sans « par quart » : les écritures
  sont datées au jour ; un découpage par quart de travail n'a pas de donnée à agréger (ADR 0159).
- **Fraîcheur tirée de la dernière écriture du journal** plutôt que du dernier échange avec le connecteur : le connecteur financier
  arrive avec VF-27 ; le bandeau « l'échange suivant a échoué » viendra avec lui. *Levé par VF-27* : voir plus bas.
- **Export CSV du tableau par site**, côté client, en-têtes dans la langue de l'interface : même contenu que le tableau affiché,
  sans nouvelle route.
- **Montants compacts** dans les indicateurs et au-dessus des barres (« 120 k$ ») ; montant exact dans les tableaux et dans le
  tableau équivalent du graphique.
- **Prévisionnel modifiable seulement quand un site est filtré** : une saisie vaut pour une semaine d'un site ; avec tous les
  sites, le graphique additionne les sites et n'offre pas la saisie. La semaine affiche sa source (calculée ou saisie) et les
  facteurs du calcul (ADR 0104).

## VF-27 — fraîcheur des données comptables

- Sous-titre : « données comptables reçues le … » = jour du **dernier chargement réussi** du connecteur financier actif ; sans
  connecteur actif ou sans chargement réussi, jour de la dernière écriture du journal (comportement de VF-22).
- Bandeau `role="note"` quand l'échange suivant a échoué : « Attention : données comptables du … ; l'échange suivant a échoué le … ».
  Sans aucun chargement réussi : « Attention : aucune donnée comptable chargée ; le dernier échange a échoué le … » (cas absent de
  la maquette). Le bandeau suit le sous-titre, avant les filtres.

## VF-44 — devise de tenue et taux de change (écart justifié)

- **Onglet « Devises »**, réservé à `finance.parametrer` comme « Imputations en reprise » : la maquette suppose une seule devise.
  L'onglet affiche la devise de tenue (« Devise de tenue : CAD ») et sa règle (figée dès le premier budget ou la première
  écriture), le bouton « Changer la devise de tenue » (modale `<dialog>`, un champ « Code de devise »), puis la liste paginée des
  taux de change (devise, en vigueur le, taux, source, ajouté par), filtrée par code de devise complet, et le bouton « Ajouter un
  taux » (modale : devise d'origine, en vigueur à partir du — le jour par défaut —, taux vers la devise de tenue). Chaque refus est
  écrit sous son champ.
- **Montant d'origine** sous le montant d'une facture étrangère, dans les comptes à payer et le journal : « Origine : 184,00 $ US
  au taux 1,5 du 28 novembre 2026 » (classe `precision`, comme la date sous le numéro de facture). Même principe sous le prix
  facturé du contrôle des prix (« Origine : 64,00 $ US au taux 1,375 »). Une pièce dans la devise de tenue n'affiche rien de plus.

## VF-45 — changement de prestataire en cours d'exercice (écart justifié)

- **Saisie d'un budget** : deux dates facultatives après l'exercice, « Période de service : du » et « au », chacune avec l'aide
  « Laissez vide pour reprendre la période d'affectation du prestataire au site. » ; un refus (période inversée ou hors de
  l'exercice, chevauchement d'un autre prestataire) est écrit sous « du », un mois hors période sous son mois. La maquette suppose
  un seul budget par site et exercice.
- **Onglet « Budgets »** : colonne « Période de service » (« du 1 juillet 2026 au 31 décembre 2026 ») après « Prestataire ».
- **Onglet « Par site »** : sous le tableau par site, un second tableau « Consommation par prestataire des sites partagés »
  (site, prestataire, période, budget, réel, engagé, écart en pastille), une ligne par budget d'un site desservi par plusieurs
  prestataires, puis une ligne « Non attribué — Hors de toute période de service » pour les écritures qu'aucune période ne
  couvre. Absent tant qu'aucun site n'est partagé. À 390 px, une carte par ligne, comme le tableau par site.
