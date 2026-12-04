# 08 — Contingents, cédules et présences

| | |
|---|---|
| Exigences | EF-17 (cycle calé sur les horaires des contingents), EF-19 (journées d'exception), EF-55 (prévision des présences) |
| Stories | VF-07 (contingents, cédules, journées d'exception), VF-16 (présences prévues et réelles, facteurs) |
| Rôles | Conseiller : **E** ; chef : **E (présences réelles)** ; gestion de contrats, gérant : **L** |
| Route | `/planification/contingents` |
| Maquette | [portable](../svg/08-contingents-presences-portable.svg) |

![Contingents et présences](../svg/08-contingents-presences-portable.svg)

## Objet

Décrire qui mange sur le site et quand : groupes de travailleurs (contingents), leur horaire en jours (14-7, 10-4, 21-7…) et
leurs dates, pour en tirer les présences prévues qui calent le cycle de menus et la prévision.

## Contenu

- Onglets : **Contingents** (liste : contingent, organisation, horaire, effectif, site, prochaine arrivée) · **Calendrier de
  présence** · **Présences prévues et réelles** (date, repas, prévu, réel saisi par le chef, écart).
- Calendrier : 14 jours par écran, « 14 jours précédents » et « 14 jours suivants » ; une ligne par contingent ; **P** écrit
  pour présent, tiret pour absent (jamais la seule couleur) ; ligne de total des personnes prévues.
- Bandeau d'information pour une **journée d'exception** convenue (EF-19) : nom, repas, effet sur le cycle.
- Commandes : « Nouveau contingent », « Importer une cédule » (fichier).
- Les horaires sont des données (jours présents, jours absents) : aucun horaire n'est connu du code.

## États

Vide : « Aucun contingent sur ce site. » Cédule incohérente (effectif > capacité du site) : avertissement EF-63.

## Accessibilité propre

Le calendrier est un **tableau** (`th scope="col"` pour les jours, `th scope="row"` pour les contingents), défilant dans sa
région à 390 et 768 px ; chaque cellule a un nom complet (« Forage, équipe A, 3 décembre : présent »).

## Responsive

390 px : calendrier dans sa région défilante (la page ne défile pas) ; 7 jours par écran. 1680 px : 21 jours par écran.

## Annotations

1. Calendrier de présence : présent écrit « P », absent « — ».
