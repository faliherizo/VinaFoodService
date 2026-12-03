# ADR 0050 — Lecture composée bornée : exception explicite à la pagination obligatoire

- **Statut :** Accepté · **Date :** 2026-11-28 · **Story :** [VM-08](../stories/VM-08.md) · **Précise :**
  [ADR 0003](0003-cqrs-sans-event-sourcing.md), [ADR 0049](0049-ligne-du-temps-composee-a-la-lecture.md)

## Contexte
La règle ArchUnit `lecturesPaginees` exige qu'une lecture exposée (méthode publique d'un gestionnaire de requête, port `…Lecture`)
rende une `Page` ou un `Optional`, sauf `@ReferentielBorne` (référentiel de ≤ 200 éléments). La ligne du temps (VM-08) rend une vue
**composée** qui ne se lit qu'entière (un axe paginé couperait une période d'antibiotique) et compte jusqu'à des milliers d'éléments :
ni une page, ni un référentiel de 200. La première livraison l'avait annotée `@ReferentielBorne` (sens détourné) et avait transformé
des records en classes pour échapper à la règle ; la revue l'a refusé.

## Options
1. Paginer la ligne du temps. Écartée : la vue n'a de sens qu'entière, et la fenêtre (≤ 92 jours) la borne déjà.
2. `@ReferentielBorne`. Écartée : l'annotation documente ≤ 200 éléments ; la détourner rend la règle muette sans le dire.
3. **Annotation dédiée `@LectureComposeeBornee(borne = "…")`**, admise explicitement par `lecturesPaginees`, qui énonce la borne
   réelle ; chaque source y est lue sous une limite et tout dépassement est refusé (code stable). Retenue.

## Décision
- `commun.application.annotation.LectureComposeeBornee` ; `ArchitectureTest.lecturesPaginees` l'admet au même titre que
  `@ReferentielBorne`.
- Seul `ConsulterLigneTempsGestionnaire.traiter` la porte ; les composants qui ne sont pas des cas d'utilisation (composition des
  antibiotiques, des résultats, libellés, sources) quittent `requete/gestionnaire` pour `suivi/application/service` et redeviennent
  des records ou des classes ordinaires.

## Conséquences
- Toute nouvelle lecture composée doit écrire sa borne ; une revue la lit dans l'annotation au lieu de la déduire du code.
- Risque : un usage de complaisance. La borne énoncée doit être vérifiée par un essai qui atteint le refus (VM-08 :
  `doitRefuserUneLigneDuTempsTropVolumineuse`, contrats « refuser explicitement un dépassement de la limite »).
