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

## Décision

- La version en vigueur à un jour J est celle activée avant **minuit du jour J+1 dans le fuseau de l'horloge de la plateforme**
  (`Clock.getZone()`), et non remplacée à cet instant. `CompositionsDateesCoutAdaptateur` reçoit la `Clock` et calcule l'instant par
  `J.plusDays(1).atStartOfDay(zone)`.
- Même règle pour le **jour d'un instant publié en facteur** par le pilotage : le jour du compte d'inventaire (`COMPTE_LE`, alerte
  d'écart) est le jour civil de la plateforme.
- Un fuseau par site reste écarté, comme dans ADR 0179 : les sites d'un tenant partagent un fuseau dans les données connues.

## Conséquences

- **Positives** : un même jour désigne le même intervalle pour la production, les prix, les versions et les bornes comptables ;
  le rapport ne dépend plus de l'heure à laquelle on le lit.
- **Négatives** : un rapport déjà lu entre 19 h et minuit (heure de l'Est) avant cette décision pouvait montrer un mets non chiffré ;
  relu, il est chiffré (calcul à la lecture, aucune donnée à migrer).
- **Hors de cette décision** : les dates comptables de `finance` restent au jour UTC (ADR 0147, ADR 0176 ; date de facture,
  semaine du contrôle des prix, date d'effet des imputations, année des demandes) ; leur passage au jour civil de la plateforme
  demande une décision propre, avec la reprise des exercices.
