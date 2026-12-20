# 66 — Avis d'alertes métier par abonnement

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-47 (être avisé des alertes nouvelles des sites et des types suivis) ; ENF-11 (moindre privilège : seules les sources lisibles se suivent) — [VF-50](../../../docs/stories/VF-50.md) | [`avis-alertes.json`](../resources/donnees/avis-alertes.json), [`alertes.json`](../resources/donnees/alertes.json), [`lots-congelation.json`](../resources/donnees/lots-congelation.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesAvisAlertes`, `EtapesLots`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le chef de cuisine n'a pas à ouvrir l'écran des alertes pour apprendre qu'un lot arrive à sa date
limite : il s'abonne, sur tous ses sites ou site par site, aux types d'alertes qu'il peut lire, et chaque alerte **nouvelle** lui
vaut **un** avis dans l'application, avec le lien vers la liste filtrée. Les avis sont émis par une tâche planifiée qui reprend le
calcul des alertes de VF-14 sous les permissions de chaque abonné (ADR 0178) ; une alerte déjà avisée, vue ou traitée ne l'est plus.

**Préparation.** Contexte du scénario 46 : tenant neuf, paramètres d'alertes par défaut (utiliser en priorité à 3 jours), le camp, la
poitrine de poulet et les catalogues de l'inventaire désignés. La tâche planifiée est coupée en essai : l'étape « le passage des
avis d'alertes a lieu » l'appelle pour le tenant du scénario.

```gherkin
# language: fr
Fonctionnalité: Avis d'alertes métier par abonnement

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « pilote » a effectué « les catalogues de l'inventaire désignés » du jeu « inventaire »
    Et « pilote » a effectué « les durées de conservation désignées » du jeu « lots-congelation »
```

## Abonnement et avis (EF-47)

```gherkin
  Scénario: EF-47 — Abonné à l'utilisation en priorité, le chef reçoit un avis de l'alerte nouvelle, avec le lien de la liste filtrée
    Étant donné la réception en lot « L-5001 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « mon abonnement à l'utilisation en priorité » du jeu « avis-alertes »
    Quand le passage des avis d'alertes a lieu
    Et « chef de cuisine » effectue « mes avis » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.nonLus » vaut « 1 »
    Et le champ « $.avis.total » vaut « 1 »
    Et le champ « $.avis.elements[0].type » vaut « UTILISER_EN_PRIORITE »
    Et le champ « $.avis.elements[0].lien » vaut « /alertes?site=${camp}&type=UTILISER_EN_PRIORITE »
    Et le champ « $.avis.elements[0].lu » vaut « false »

  Scénario: EF-47 — Une même alerte n'est avisée qu'une fois
    Étant donné la réception en lot « L-5001 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « mon abonnement à l'utilisation en priorité » du jeu « avis-alertes »
    Et le passage des avis d'alertes a lieu
    Quand le passage des avis d'alertes a lieu
    Et « chef de cuisine » effectue « mes avis » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.avis.total » vaut « 1 »

  Scénario: EF-47 — Un avis lu ne compte plus parmi les non lus
    Étant donné la réception en lot « L-5001 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « mon abonnement à l'utilisation en priorité » du jeu « avis-alertes »
    Et le passage des avis d'alertes a lieu
    Et « chef de cuisine » a effectué « mes avis » du jeu « avis-alertes »
    Quand « chef de cuisine » effectue « la lecture de mon avis » du jeu « avis-alertes »
    Alors la réponse a le statut 204
    Et « chef de cuisine » effectue « mes avis » du jeu « avis-alertes »
    Et le champ « $.nonLus » vaut « 0 »
    Et le champ « $.avis.elements[0].lu » vaut « true »

  Scénario: EF-47 — Sans abonnement, aucun avis
    Étant donné la réception en lot « L-5001 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Quand le passage des avis d'alertes a lieu
    Et « chef de cuisine » effectue « mes avis » du jeu « avis-alertes »
    Alors la réponse a le statut 200
    Et le champ « $.avis.total » vaut « 0 »
```

## Portée et moindre privilège (ENF-11)

```gherkin
  Scénario: ENF-11 — Un site hors de la portée n'existe pas
    Quand « chef de cuisine » effectue « mon abonnement à un site inconnu » du jeu « avis-alertes »
    Alors la réponse a le statut 404
    Et le champ « $.code » vaut « pilotage.site.introuvable »

  Scénario: ENF-11 — Le chef ne règle pas les abonnements des rôles
    Quand « chef de cuisine » effectue « les abonnements des rôles » du jeu « avis-alertes »
    Alors la réponse a le statut 403
```
