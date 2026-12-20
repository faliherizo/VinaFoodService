# 72 — Compteur des avis non lus et conservation des avis d'alertes

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-47 (être avisé des alertes nouvelles : compteur des non lus dans l'en-tête) ; ENF-05 (minimisation : durée de conservation des avis fixée par le tenant) — [VF-56](../../../docs/stories/VF-56.md) | [`avis-alertes.json`](../resources/donnees/avis-alertes.json), [`lots-congelation.json`](../resources/donnees/lots-congelation.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesAvisAlertes`, `EtapesLots`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Chaque écran dit au chef combien d'avis il n'a pas lus, sans ouvrir la liste des alertes ; le compte
baisse dès qu'il marque un avis lu. Les avis ne s'accumulent pas sans fin : ceux qui dépassent la durée de conservation du tenant
(90 jours tant qu'il ne l'a pas fixée, de 7 à 730 jours) sont détruits par la purge planifiée de la rétention, lus ou non
(ADR 0184), et l'opération est consignée au registre.

**Préparation.** Contexte du scénario 66. Les tâches planifiées (avis, purge) sont coupées en essai : les étapes « le passage des
avis d'alertes a lieu » et « le passage de la purge de conservation a lieu » les appellent pour le tenant du scénario. L'âge d'un avis
n'est publié par aucune route : l'étape « les avis d'alertes du tenant ont été émis il y a … jours » recule leur date d'émission.

```gherkin
# language: fr
Fonctionnalité: Compteur des avis non lus et conservation des avis d'alertes

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « pilote » a effectué « les catalogues de l'inventaire désignés » du jeu « inventaire »
    Et « pilote » a effectué « les durées de conservation désignées » du jeu « lots-congelation »
    Et la réception en lot « L-7201 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « mon abonnement à l'utilisation en priorité » du jeu « avis-alertes »
    Et le passage des avis d'alertes a lieu
```

## Compteur des avis non lus (EF-47)

```gherkin
  Scénario: EF-47 — L'en-tête compte mon avis non lu
    Quand « chef de cuisine » effectue « mes avis non lus » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.nonLus » vaut « 1 »

  Scénario: EF-47 — Le compteur baisse dès que je marque mon avis lu
    Étant donné « chef de cuisine » a effectué « mes avis » du jeu « avis-alertes »
    Et « chef de cuisine » a effectué « la lecture de mon avis » du jeu « avis-alertes »
    Quand « chef de cuisine » effectue « mes avis non lus » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.nonLus » vaut « 0 »

  Scénario: EF-47 — Le compteur d'une autre personne ne compte pas mes avis
    Quand « pilote » effectue « mes avis non lus » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.nonLus » vaut « 0 »
```

## Conservation des avis (ENF-05)

```gherkin
  Scénario: ENF-05 — Sans durée fixée, un avis de plus de 90 jours est détruit par la purge
    Étant donné les avis d'alertes du tenant ont été émis il y a « 91 » jours
    Quand le passage de la purge de conservation a lieu
    Et « chef de cuisine » effectue « mes avis » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.avis.total » vaut « 0 »
    Et le champ « $.nonLus » vaut « 0 »

  Scénario: ENF-05 — Un avis récent reste
    Quand le passage de la purge de conservation a lieu
    Et « chef de cuisine » effectue « mes avis » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.avis.total » vaut « 1 »

  Scénario: ENF-05 — La durée fixée par le tenant prévaut sur les 90 jours
    Étant donné « pilote » a effectué « la conservation des avis pendant un an » du jeu « avis-alertes »
    Et les avis d'alertes du tenant ont été émis il y a « 91 » jours
    Quand le passage de la purge de conservation a lieu
    Et « chef de cuisine » effectue « mes avis » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.avis.total » vaut « 1 »

  Scénario: ENF-05 — Une durée de moins d'une semaine est refusée sur son champ
    Quand « pilote » effectue « la conservation des avis pendant six jours » du jeu « avis-alertes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « durees.AVIS_ALERTES » avec le code « retention.duree-hors-bornes »
```
