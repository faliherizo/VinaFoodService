# 55 — Exclusion effective des données et contrôles de cohérence : une donnée exclue n'entre plus dans les calculs, cinq contrôles réglables

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-63 (contrôles de cohérence, données exclues des analyses et des recommandations), EF-62 (traçabilité) — [VF-39](../../../docs/stories/VF-39.md) | [`anomalies.json`](../resources/donnees/anomalies.json), [`controles-coherence.json`](../resources/donnees/controles-coherence.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Une saisie que la conseillère a **exclue des calculs** après examen d'une anomalie ne doit plus tirer
la prévision des présences, la popularité, les quantités recommandées ni le coût des portions servies ; le calcul le dit par un
facteur `EXCLUSIONS` (ADR 0104), et la donnée reste saisie. Une décision plus récente (justifiée) lève l'exclusion. Cinq contrôles
de cohérence entre données s'ajoutent aux détecteurs (servi supérieur au produit, perte supérieure au stock, réception supérieure à
la commande, prix reçu hors intervalle, modification après clôture), chacun réglable par le tenant dans ses bornes (ADR 0167).

**Préparation.** Celle du scénario 49 : tenant neuf, le camp, le dîner désigné pour la prévision et la production, la présence
réelle d'hier saisie puis corrigée trois fois (anomalie « corrections répétées »).

```gherkin
# language: fr
Fonctionnalité: Exclusion effective des données et contrôles de cohérence

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp » du jeu « anomalies »
    Et « pilote » a effectué « le catalogue des types de repas » du jeu « anomalies »
    Et « pilote » a effectué « le dîner » du jeu « anomalies »
    Et « pilote » a effectué « la désignation des types de repas de la prévision » du jeu « anomalies »
    Et « pilote » a effectué « la désignation des types de repas de la production » du jeu « anomalies »
    Et « chef de cuisine » a effectué « la présence réelle de 143 au dîner d'hier » du jeu « anomalies »
    Et « chef de cuisine » a effectué « la correction à 310 du dîner d'hier » du jeu « anomalies »
    Et « chef de cuisine » a effectué « la correction à 145 du dîner d'hier » du jeu « anomalies »
    Et « chef de cuisine » a effectué « la nouvelle correction à 310 du dîner d'hier » du jeu « anomalies »
    Et « conseillère en alimentation » a effectué « les anomalies du camp » du jeu « anomalies »
```

## Exclusion effective (EF-63)

```gherkin
  Scénario: EF-63 — Sans exclusion, la prévision ne publie aucun facteur d'exclusion
    Quand « conseillère en alimentation » effectue « la prévision du dîner de demain » du jeu « controles-coherence »
    Alors la réponse a le statut 200
    Et le champ « $.lignes[0].facteurs[?(@.source == 'EXCLUSIONS')] » compte 0 élément

  Scénario: EF-63 — Une présence exclue des calculs sort de l'historique de la prévision, qui le dit
    Étant donné « conseillère en alimentation » a effectué « l'exclusion motivée de l'anomalie » du jeu « anomalies »
    Quand « conseillère en alimentation » effectue « la prévision du dîner de demain » du jeu « controles-coherence »
    Alors la réponse a le statut 200
    Et le champ « $.lignes[0].facteurs[?(@.source == 'EXCLUSIONS')].valeur » vaut « [1] »
    Et le champ « $.lignes[0].facteurs[?(@.source == 'EXCLUSIONS')].effet » vaut « [0] »

  Scénario: EF-63 — Une justification postérieure lève l'exclusion
    Étant donné « conseillère en alimentation » a effectué « l'exclusion motivée de l'anomalie » du jeu « anomalies »
    Et « conseillère en alimentation » a effectué « la justification motivée de l'anomalie » du jeu « controles-coherence »
    Quand « conseillère en alimentation » effectue « la prévision du dîner de demain » du jeu « controles-coherence »
    Alors la réponse a le statut 200
    Et le champ « $.lignes[0].facteurs[?(@.source == 'EXCLUSIONS')] » compte 0 élément
```

## Contrôles de cohérence réglables (EF-63)

```gherkin
  Scénario: EF-63 — Les cinq contrôles de cohérence sont au catalogue, actifs, avec leurs bornes
    Quand « pilote » effectue « les paramètres des anomalies » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.reglages » compte 10 éléments
    Et le champ « $.reglages[4].type » vaut « SERVI_SUPERIEUR_PRODUIT »
    Et le champ « $.reglages[4].actif » vaut « true »
    Et le champ « $.reglages[6].type » vaut « RECEPTION_SUPERIEURE_COMMANDE »
    Et le champ « $.reglages[6].seuil.parDefaut » vaut « 5 »
    Et le champ « $.reglages[7].seuil.unite » vaut « POURCENTAGE »
    Et le champ « $.reglages[9].type » vaut « MODIFICATION_APRES_CLOTURE »
    Et le champ « $.reglages[9].seuil.unite » vaut « JOURS »
    Et le champ « $.reglages[9].fenetre.unite » vaut « SANS_OBJET »

  Scénario: EF-63 — L'administration règle la tolérance des prix reçus, sur la version lue
    Quand « pilote » effectue « une tolérance de prix de 15 % » du jeu « controles-coherence »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-63 — Une tolérance de réception hors de ses bornes est refusée, champ par champ
    Quand « pilote » effectue « une tolérance de réception hors bornes » du jeu « controles-coherence »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « reglages[0].seuil » avec le code « pilotage.anomalies.seuil-invalide »
```
