# ADR 0104 — Recommandations explicables par stratégies

- **Statut :** Accepté · **Date :** 2026-12-03 · **Stories :** VF-16 à VF-20 · **Exigences :** EF-25, EF-26, EF-48, EF-49, EF-55, EF-64

## Contexte
Plusieurs fonctions proposent des décisions au personnel :
- la prévision des présences ;
- les quantités à produire ;
- les choix de menus ;
- le réemploi des surplus ;
- l'optimisation des ingrédients communs.

L'appel demande que la recommandation **présente ses facteurs** (3.2.10.11), et que le personnel puisse la modifier (3.2.4.9).

## Options
1. Un modèle d'apprentissage opaque.
2. **Des stratégies déterministes**, sélectionnées et paramétrées par le tenant (moyenne pondérée, saisonnalité, correction par le
   biais historique), dont chaque calcul publie ses facteurs.
3. Des règles fixes dans le code.

## Décision
**Option 2.**
- **Le port** : `StrategiePrevision` (et ses semblables) rend une `Recommandation` portant valeur, intervalle, et **facteurs**
  (nom, valeur, poids, source).
- **Le choix** : la stratégie et ses paramètres sont des données du tenant, versionnées.
- **Les écarts** : un écart entre recommandé et réalisé est conservé et alimente la correction suivante.
- **La suite** : un modèle d'apprentissage pourra s'ajouter derrière le même port (feuille de route, année 3), à condition de
  publier ses facteurs.

## Conséquences
- (+) Des recommandations vérifiables, défendables devant le client, et testables (déterministes).
- (−) Une précision initiale moindre qu'un modèle entraîné ; elle compense par la correction du biais à partir des écarts observés.
