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

## Écarts de la livraison VF-31

Les anomalies (EF-63) et le journal d'audit des saisies (EF-62) sont livrés par VF-31
([ADR 0155](../../adr/0155-anomalies-de-saisie-calculees-a-la-lecture-registre-de-detecteurs.md),
[ADR 0156](../../adr/0156-journal-des-saisies-par-interception-en-ajout-seul.md)). La maquette portable (SVG) n'est pas redessinée ;
les écarts justifiés ci-dessous font foi.

| Maquette | Livraison | Motif |
|---|---|---|
| Une route `/administration/journal` étendue d'un onglet « Anomalies » | Trois routes sous une même navigation par onglets (liens, `aria-current`) : **Anomalies** (`/administration/anomalies`), **Journal d'audit des saisies** (`/administration/saisies`), **Journal de configuration** (`/administration/journal`, existant). Seuls les onglets permis sont offerts. | Chaque onglet a sa propre permission (`pilotage.anomalies.lire`, `audit.saisies.lire`, `audit.configuration.lire`) et son module ; une route par écran garde l'adresse partageable, l'aide de l'écran et le contrôle d'accès par route. |
| Onglet « Anomalies (n) » | Libellé « Anomalies » ; le nombre à examiner est annoncé sous les filtres (« n anomalies depuis le …, dont m à examiner »), en `aria-live` | Le compte exige le calcul des anomalies : il n'est fait que sur l'écran des anomalies, pas à chaque onglet. |
| Filtres : type, site, depuis ; « Exporter » | Type, site, **état** et premier jour (dans l'adresse) ; pas d'export | L'état permet de revoir les anomalies justifiées ou exclues ; l'export est un point ouvert (le journal de configuration a déjà le sien). |
| Types : corrections répétées, écart hors norme, saisie incohérente, exclue des calculs | Corrections répétées, écart hors norme, saisie incohérente, **modification tardive** ; « exclue des calculs » est un **état** | « Exclue » est une décision sur une anomalie, pas un type ; la modification tardive est demandée par EF-63 (modifications suspectes). |
| États : À examiner, Corrigée, Justifiée | À examiner, Prise en charge, Justifiée, Exclue des calculs | Une anomalie corrigée disparaît d'elle-même (calcul à la lecture) : l'état « Corrigée » n'a rien à montrer. |
| Modale « Examiner » : historique de l'objet, auteur, valeurs successives | Facteurs publiés (valeurs successives, nombre de corrections, rôles des auteurs, médiane, bornes, score…), analyses qu'elle peut fausser ; lien « Historique de la donnée » vers le journal des saisies filtré sur la donnée | L'auteur n'est jamais nommé dans une anomalie (rôle seulement, ADR 0104) ; l'historique nominatif relève du journal, sous `audit.saisies.identifier`. |
| Décision « Corriger » | Lien « Corriger la donnée » vers l'écran où elle se saisit (prévisions de présence, journée de production, inventaire) ; décisions enregistrées : prendre en charge, justifier (motif), exclure des calculs (motif) | La correction se fait dans le module propriétaire de la donnée ; la décision est consignée en ajout seul. |
| Journal d'audit (onglet) | Journal des **saisies** de terrain (présences, production, comptes d'inventaire) : nature, jour, valeur, auteur nommé ou réduit à ses rôles ; filtres nature, donnée, période ; paginé | Le journal de configuration du socle couvre déjà les modifications de configuration ; EF-62 manquait de la trace des saisies opérationnelles. |
| 390 px : filtres repliables | Filtres en colonne, tableau en cartes libellées ; onglets qui passent à la ligne | Les filtres sont peu nombreux ; aucun repli nécessaire. |

## Écarts de la livraison VF-39

| Maquette | Livraison | Motif |
|---|---|---|
| Annotation 1 : seuils de détection, données du tenant (sans écran) | Quatrième onglet **Seuils des anomalies** (`/administration/anomalies/seuils`), offert sous `pilotage.anomalies.configurer` : un groupe par type (activation, seuil, fenêtre s'il en a une, bornes), « Enregistrer les seuils » | Les seuils étaient réglables par l'API seulement ; l'onglet les rend administrables à côté des anomalies qu'ils produisent ([ADR 0167](../../adr/0167-exclusion-effective-des-donnees-et-controles-de-coherence.md)). |
| Types : corrections répétées, écart hors norme, saisie incohérente, exclue des calculs | S'ajoutent servi supérieur au produit, perte supérieure au stock, réception supérieure à la commande, prix reçu hors intervalle, modification après clôture ; « Corriger la donnée » mène à l'inventaire (pertes) ou aux réceptions | Contrôles de cohérence entre données demandés par EF-63. |

## Écarts de la livraison VF-83

| Maquette | Livraison | Motif |
|---|---|---|
| « Exporter » à côté des filtres | Bouton **« Exporter en CSV »** sous les filtres : toutes les anomalies des filtres de l'adresse (site, type, état, premier jour), toutes pages ; « Export des anomalies en préparation… » annoncé, refus affiché (plus de 5 000 anomalies : 422) | Format et colonnes : hypothèse de travail sur Q-39 ([VF-83](../../stories/VF-83.md)) ; CSV neutralisé du socle, comme les autres exports ; l'export est consigné au journal des accès (ADR 0196). |
