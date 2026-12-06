# ADR 0124 — Valorisation de l'inventaire au coût moyen pondéré perpétuel, valeur figée sur chaque mouvement

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-11](../stories/VF-11.md) · **Exigences :** EF-31, EF-35
- **S'appuie sur :** [ADR 0123](0123-journal-des-mouvements-d-inventaire-en-ajout-seul.md) (journal en ajout seul),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (stratégies)

## Contexte

EF-31 demande la valeur des stocks par site ; EF-35 la valeur des entrées et des utilisations d'une période. Les prix d'achat
varient d'une réception à l'autre ; une valeur recalculée à chaque lecture avec le prix du jour changerait le passé.

## Options

(a) **Prix courant** du fournisseur à la lecture ; (b) **premier entré, premier sorti** (lots) ; (c) **coût moyen pondéré
perpétuel**, figé sur chaque mouvement ; (d) dernier coût d'achat.

## Décision

**(c), derrière la stratégie `PolitiqueValorisation`** (seule offerte : `PolitiqueValorisationCoutMoyenPondere`).
- Une entrée (et un transfert entrant qui en porte un) vaut son coût d'achat, exigé (`inventaire.cout.requis`), de 0 à
  1 000 000 $ par unité principale.
- Tout autre mouvement vaut le coût moyen de la position : valeur ÷ quantité si la quantité est positive ; sinon le dernier
  coût d'entrée ; sinon 0.
- Un mouvement qui ramène la quantité à zéro emporte toute la valeur restante : aucun reste d'arrondi ne survit.
- Le coût unitaire (6 décimales) et la valeur (4 décimales) sont **figés** sur le mouvement ; la valeur d'un site est la somme
  des valeurs ; les montants rendus sont arrondis au cent une seule fois.

## Conséquences

- **Positives** : valeur stable dans le temps et explicable par le journal ; pas de suivi de lots requis.
- **Négatives** : ne reflète pas l'ordre physique de consommation (la méthode FIFO pourra s'ajouter comme autre stratégie) ;
  une position négative (sorties au-delà du compté) est valorisée au dernier coût connu jusqu'à la prochaine prise.
