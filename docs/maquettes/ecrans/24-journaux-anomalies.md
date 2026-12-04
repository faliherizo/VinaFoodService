# 24 — Journaux et anomalies

| | |
|---|---|
| Exigences | EF-62 (traçabilité des actions, modifications, validations), EF-63 (contrôles de cohérence, anomalies) |
| Story | VF-31 |
| Rôles | Administrateur : **L** (journaux d'audit et de configuration) ; le conseiller reçoit les anomalies de ses sites par les alertes (fiche 01) |
| Route | `/administration/journal` (existante, étendue d'un onglet « Anomalies ») |
| Maquette | [portable](../svg/24-journaux-anomalies-portable.svg) |

![Journaux et anomalies](../svg/24-journaux-anomalies-portable.svg)

## Contenu

- Onglets : **Anomalies (n)** · **Journal d'audit** · **Journal de configuration** (écran existant du socle).
- Filtres : type, site, depuis ; « Exporter ».
- Tableau des anomalies : détectée le, type (corrections répétées, écart hors norme, saisie incohérente, exclue des calculs),
  objet, site, état (À examiner, Corrigée, Justifiée), « Examiner » ou « Consulter ».
- « Examiner » ouvre une modale : historique de l'objet, auteur, valeurs successives ; décisions « Corriger », « Justifier »
  (motif), « Exclure des calculs » (la donnée reste, mais ne fausse plus les analyses ni les recommandations).

## États

Aucune anomalie : « Aucune anomalie détectée depuis le 2026-11-26. » Journal volumineux : pagination côté serveur et
lecture bornée (ADR 0050).

## Accessibilité propre

Type d'anomalie écrit dans une pastille ; dates complètes dans le nom accessible.

## Responsive

390 px : filtres repliables, tableau en cartes.

## Annotations

1. Types d'anomalies et seuils de détection : données du tenant.
