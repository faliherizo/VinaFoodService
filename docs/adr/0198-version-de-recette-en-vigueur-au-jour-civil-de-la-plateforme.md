# ADR 0198 — Version de recette en vigueur à un jour : minuit du lendemain dans le fuseau de la plateforme, pas en UTC

- **Statut :** Accepté · **Date :** 2026-12-22 · **Story :** VF-80 · **Exigences :** EF-13, EF-14, EF-15, EF-16, EF-47
- **Corrige :** [ADR 0128](0128-rapports-de-couts-calcules-a-la-lecture-attribution-sequentielle.md) (« la version en vigueur à un
  jour est celle activée avant minuit UTC du lendemain ») · **Aligne sur :**
  [ADR 0179](0179-rapports-comptables-par-registre-et-presences-prevues.md) (jour civil borné dans le fuseau de l'horloge,
  `Clock.getZone()`)

## Contexte

Les rapports de coûts (VF-24) chiffrent les portions servies d'une période avec la version de recette **en vigueur au jour de
référence**. ADR 0128 fixait l'instant de lecture à minuit **UTC** du lendemain, écart consigné comme accepté (« une activation du
soir, heure de l'Est, compte pour le lendemain »). Tout le reste du métier raisonne au **jour civil de la plateforme**
(`vinafood.fuseau-horaire`, America/Toronto) : `Horloge.aujourdhui()`, jours de production, jours de référence des rapports, bornes de
journée des rapports comptables (ADR 0179).

Conséquence observée (VF-80) : entre 19 h et minuit, heure de Toronto (00 h – 05 h UTC), une recette activée dans la soirée n'est
pas en vigueur « aujourd'hui » pour le rapport, alors que le jour de référence de la période en cours **est** aujourd'hui : le dîner
servi hier, chiffré à la version du jour de référence, vaut 0 $ (mets non chiffré). Le scénario BDD EF-15 échouait à ces heures-là.

## Options

| Option | Pour | Contre | Retenue |
|---|---|---|---|
| A. Garder l'instant UTC (ADR 0128) et recaler le jeu BDD | Aucun code produit changé | Le défaut reste pour l'utilisateur : un rapport lu le soir (heure de l'Est) ne chiffre pas une recette activée le jour même ; le jour des versions diverge de celui de la production, des prix et des bornes comptables | Non |
| B. **Fuseau de la plateforme** (`Clock.getZone()`, `vinafood.fuseau-horaire`) | Même jour civil que `Horloge.aujourdhui()`, que le jour de référence des rapports (`AssemblageRapport`, lignes 60 et 89) et que les bornes de journée d'ADR 0179 ; aucune lecture nouvelle | Ignore le fuseau propre au site | **Oui** |
| C. Fuseau du site (`Implantation.fuseau`, employé par `inventaire`, `menu`, `traiteur`) | Jour vécu sur place | Incohérent avec le jour de référence de la période, calculé dans le fuseau de la plateforme (`AssemblageRapport`, ADR 0179) : la version et le jour de référence désigneraient deux intervalles différents ; demande de lire le fuseau de chaque site chiffré | Non |
| D. Fuseau du tenant (`locataire.FuseauHoraire`) | Jour civil du client | Pas encore porté par l'horloge : arrive avec MT-01 ; le retenir aujourd'hui romprait l'alignement avec le reste du calcul | Non (suivi) |

## Décision

- La version en vigueur à un jour J est celle activée avant **minuit du jour J+1 dans le fuseau de l'horloge de la plateforme**
  (`Clock.getZone()`), et non remplacée à cet instant. `CompositionsDateesCoutAdaptateur` reçoit la `Clock` et calcule l'instant par
  `J.plusDays(1).atStartOfDay(zone)`.
- Même règle pour le **jour d'un instant publié en facteur** par le pilotage : le jour du compte d'inventaire (`COMPTE_LE`, alerte
  d'écart) est le jour civil de la plateforme.
- Le fuseau du site n'est pas retenu, alors que chaque site porte le sien (`Implantation.fuseau`) et que `inventaire`, `menu` et
  `traiteur` s'en servent : divergence **assumée**, pour que la version, le jour de référence et les bornes de journée d'ADR 0179
  désignent le même intervalle. Pour un site hors du fuseau de la plateforme, « le jour J » des rapports de coûts n'est pas le
  jour J vécu au site.

## Conséquences

- **Positives** : un même jour désigne le même intervalle pour la production, les prix, les versions et les bornes comptables ;
  le rapport ne dépend plus de l'heure à laquelle on le lit.
- **Négatives** : un rapport déjà lu entre 19 h et minuit (heure de l'Est) avant cette décision pouvait montrer un mets non chiffré ;
  relu, il est chiffré (calcul à la lecture, aucune donnée à migrer). Le jour du compte publié en facteur (`COMPTE_LE`,
  `SourceEcartsInventaire`) est celui de la plateforme, alors que l'inventaire date le même compte dans le fuseau du site
  (`PeriodeLecture`, `BilanSiteGestionnaire`, `DateOuverture`) : pour un site hors du fuseau de la plateforme, les deux dates
  peuvent différer d'un jour. Le suivi passe par MT-01 ou par un fuseau par site.
- **Hors de cette décision** : les dates comptables de `finance` restent au jour UTC (ADR 0147, ADR 0176 ; date de facture,
  semaine du contrôle des prix, date d'effet des imputations, année des demandes) ; leur passage au jour civil de la plateforme
  demande une décision propre, avec la reprise des exercices.
- **Suivi** : quand le fuseau du tenant (MT-01) remplacera celui de la plateforme, l'horloge par tenant devra alimenter ensemble
  `CompositionsDateesCoutAdaptateur`, `BornesJournee` et `SourceEcartsInventaire`, pour que les trois continuent de désigner le
  même jour.
