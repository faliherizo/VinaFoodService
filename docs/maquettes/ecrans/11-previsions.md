# 11 — Prévisions de présence et quantités recommandées

| | |
|---|---|
| Exigences | EF-55 (prévoir les présences), EF-25 (quantités recommandées par mets), EF-64 (facteurs), EF-27 (ajustement tracé) |
| Stories | VF-16 (prévision de fréquentation), VF-18 (quantités recommandées et facteurs) |
| Rôles | Conseiller, gestion de contrats, gérant : **L** ; chef : **L, ajuster** |
| Route | `/planification/previsions` |
| Maquettes | [liste](../svg/11-previsions-portable.svg) · [modale des facteurs](../svg/11-previsions-facteurs-modale.svg) |

![Prévisions](../svg/11-previsions-portable.svg)

## Liste

- Filtres : site, du, au. Sous-titre : la **stratégie** du tenant et sa version (ADR 0104).
- Tableau « Présences prévues » : date, repas, contingents présents, prévision, intervalle, réel, écart, « Pourquoi ce
  chiffre ? ».
- Tableau « Quantités recommandées » du repas choisi : mets, popularité, recommandé, ajusté par le chef, motif.

![Pourquoi ce chiffre](../svg/11-previsions-facteurs-modale.svg)

## Modale « Pourquoi ce chiffre ? »

`<dialog>` titrée par la question elle-même. Intervalle et stratégie ; tableau des **facteurs** (facteur, valeur, effet en
personnes, source : cédules, écarts historiques, saison, météo, événement hors norme, type de travaux) ; ajustement (valeur
et **motif obligatoire**) ; « Enregistrer l'ajustement », « Annuler ». L'ajustement est tracé et son écart au réel corrige
les prévisions suivantes. Le même motif sert aux quantités par mets.

## États

Pas assez d'historique : la prévision se replie sur les contingents et le dit (« Historique insuffisant : prévision égale aux
contingents »). Source indisponible (météo) : le facteur est marqué « non disponible » et exclu, jamais inventé.

## Accessibilité propre

La modale renvoie le focus au bouton « Pourquoi ce chiffre ? » de la ligne d'origine ; le motif manquant donne « Erreur :
indiquez le motif de l'ajustement ».

## Responsive

390 px : tableau en cartes (date et repas, prévision et intervalle, réel et écart, bouton pleine largeur) ; modale plein
écran.

## Annotations

- Liste : 1. Chaque prévision a son explication.
- Modale : 1. Facteurs, poids et sources (EF-64).

## Écarts de réalisation

- **VF-16** : au-dessus du tableau, les commandes « Saisir le réel », « Facteurs » (lister, déclarer et retirer les travaux
  et les événements du site) et « Paramètres » (stratégie du tenant, versionnée) ouvrent chacune une modale `<dialog>`,
  proposée selon la permission. Le tableau « Quantités recommandées » et l'ajustement avec motif viendront avec VF-18
  ([VF-16](../../stories/VF-16.md#écran--maquette-11-previsions)).
- **VF-18** ([VF-18](../../stories/VF-18.md)) : la colonne « Quantités » du tableau des présences affiche, sous celui-ci, la
  section « Quantités recommandées — repas, date » du repas choisi : présences de départ, stratégie et sa version, déduction ou
  non des surplus, puis le tableau mets, popularité (part du mets), recommandé (portions entières), intervalle et « Pourquoi ce
  chiffre ? ». La modale des facteurs de la quantité liste présences prévues, popularité, portions servies par convive et
  surplus utilisables, avec valeur, effet en portions (la somme des effets est la quantité) et services observés. La commande
  « Paramètres des quantités » (permission `prevision.parametrer`) règle la stratégie, la fenêtre, le minimum et la déduction
  des surplus. **Écart** : les colonnes « ajusté par le chef » et « motif » ne sont pas sur cet écran ; l'ajustement motivé
  se fait dans « Ma journée » (planifiée contre produite, EF-27, fiche 02), où le recommandé pré-remplit la planifiée.
  L'ajustement motivé de la **prévision des présences** dans la modale reste à faire.
