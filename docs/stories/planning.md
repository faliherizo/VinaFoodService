# Planning de traitement des stories

Établi le 4 décembre 2026. Il ordonne le reste du [carnet](README.md) par **vagues**. Une vague compte au plus **deux stories
indépendantes** : elles touchent des modules différents, et aucune ne dépend de l'autre. Chacune est confiée à un agent, dans
sa branche `feature/VF-xx` et son worktree. On fusionne une story dans `develop` après sa revue `gardien-architecture` et ses
essais ciblés. Ensuite seulement, l'autre story de la vague rattrape `develop`.

Les numéros d'ADR sont réservés par story pour éviter les collisions entre deux branches.

| Vague | Stories (en parallèle) | Modules | Dépendances satisfaites par | ADR réservés |
|---|---|---|---|---|
| 1 | VF-26 ∥ VF-03 | `identite` ∥ `tarification`, `integration` | VF-01b ∥ VF-02 | 0111 ∥ 0112 |
| 2 | VF-04 ∥ VF-32 | `recette` ∥ `locataire` | VF-02 ∥ VF-01a | 0113 ∥ 0114 |
| 2b | VF-03b, puis VF-03c | `tarification`, `identite` (port) ; `tarification` | VF-26 + VF-03 ; VF-03 | 0139 ; — |
| 3 | VF-05 ∥ VF-06 | `recette` ∥ `cout` | VF-04 ∥ VF-03 + VF-04 | 0115 ∥ 0116 |
| 4 | VF-08 | `menu`, `cout` | VF-06, VF-07 | 0117 |
| 5 | VF-09 | `approvisionnement`, `notification` | VF-08 | 0118 |
| 6 | VF-10 ∥ VF-28 | `approvisionnement`, `inventaire` ∥ `integration` | VF-09 ∥ VF-03 + VF-09 | 0119 ∥ 0120 |
| 7 | VF-11 ∥ VF-21 | `inventaire` ∥ `finance`, `tarification` | VF-10 ∥ VF-10 | 0121 ∥ 0122 |
| 8 | VF-12 ∥ VF-13 | `inventaire` ∥ `production` | VF-11 ∥ VF-11 | 0123 ∥ 0124 |
| 9 | VF-14 ∥ VF-22 | `pilotage`, `notification` ∥ `finance` | VF-12 + VF-13 ∥ VF-21 | 0125 ∥ 0126 |
| 10 | VF-15 ∥ VF-17 | `synchronisation` ∥ `prevision`, `menu` | VF-10 + VF-13 ∥ VF-13 + VF-16 | 0127 ∥ 0128 |
| 11 | VF-18 ∥ VF-23 | `prevision` ∥ `finance`, `inventaire` | VF-17 ∥ VF-11 | 0129 ∥ 0130 |
| 12 | VF-19 ∥ VF-24 | `menu` ∥ `pilotage`, `cout` | VF-17 + VF-13 ∥ VF-06 + VF-13 | 0131 ∥ 0132 |
| 13 | VF-20 ∥ VF-25 | `menu`, `cout`, `prevision` ∥ `pilotage` | VF-19 ∥ VF-24 | 0133 ∥ 0134 |
| 14 | VF-27 ∥ VF-29 | `integration`, `finance` ∥ `integration` (reprise) | VF-22 ∥ VF-04 + VF-11 | 0135 ∥ 0136 |
| 15 | VF-30 ∥ VF-31 | `traiteur` ∥ `pilotage`, `audit` | VF-13 ∥ VF-11 + VF-13 | 0137 ∥ 0138 |
| 16 | VF-34 ∥ VF-35, puis VF-36 | `perf` ∥ `pentest` ; docs | lot D ; lot E | — |
| 17 | E2E par exigence | `e2e` | toutes | — |

Remarques :
- **Vague 6** : VF-10 et VF-28 touchent toutes deux la réception (avis de livraison). VF-28 se limite à l'adaptateur
  `integration` et passe par le port que VF-10 expose. Si VF-10 n'est pas encore fusionnée, VF-28 attend.
- **Vague 2b** : VF-03b et VF-03c touchent toutes deux `tarification` ; elles se suivent dans la même branche de vague.
  VF-03b attend la fusion de VF-26 (organisation de l'utilisateur) ; VF-03c ne dépend que de VF-03.
- **Vagues 7 et 11** : VF-11 puis VF-23 touchent `inventaire`. VF-23 n'écrit des mouvements que par le port de VF-11.

## Fin de série

1. `./mvnw verify` dans `backend/`, `npm run verifier` dans `frontend/`, puis la suite e2e complète et `ecrans.spec.ts` aux
   4 largeurs.
2. **E2E par exigence** : une suite Playwright pilotée par des données JSON (`e2e/donnees/exigences/EF-xx.json`) valide chaque
   exigence fonctionnelle EF-01 à EF-64 du client par au moins un scénario. Une exigence encore sans écran est marquée
   explicitement « non servie ». Elle n'est jamais sautée en silence.
3. Mutation (PIT, Stryker) et tir JMeter, la nuit.

## Règles communes aux agents

- Les fichiers exclus du dépôt public ne sont jamais commités : documents de l'appel, dossier d'analyse, rapports de
  pentest, PDF, fichiers Office. La recherche `git grep` des noms du client doit rester vide.
- Avant **chaque** commit : `gitnexus analyze --index-only --skip-agents-md .`, puis `gitnexus detect-changes`.
- Les essais sont ciblés : test Maven par classe, BDD, ArchUnit, Vitest par fichier. Le `verify` complet attend la fin de
  série.
- L'e2e Playwright se joue au moment de la fusion, sur les ports E2E (8122, 5191). Les deux agents ne lancent pas de pile
  locale en même temps.
- L'interface suit la maquette de son écran ([maquettes](../maquettes/README.md)). Un écart est justifié dans la fiche, et
  la maquette est mise à jour.
