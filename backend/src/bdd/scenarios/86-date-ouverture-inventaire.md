# 86 — Date d'ouverture de l'inventaire repris : mouvements datés du jour saisi, bornes, rejeu sans doublon

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-59 (reprise des inventaires), EF-33 (inventaire théorique), EF-35 (bilan d'une période) — [VF-64](../../../docs/stories/VF-64.md), [ADR 0136](../../../docs/adr/0136-reprise-des-donnees-cibles-publiees-par-les-modules-lots-rejouables.md) | [`date-ouverture.json`](../resources/donnees/date-ouverture.json), [`reprise-inventaire.json`](../resources/donnees/reprise-inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le stock compté un jour et chargé un autre jour entre à l'inventaire à la date où il a été compté : le
bilan de ce jour le porte, celui de la veille l'ignore. La date ne peut être ni future, ni dans une période close, ni postérieure à un
mouvement du site. Recharger le même fichier, même à une autre date, ne double rien.

**Préparation.** Celle du scénario 65 : tenant neuf, camp Nord, poitrine de poulet au kilogramme. Les jours sont relatifs à la date
de la plateforme ; un jour vieux de 70 jours est toujours d'un mois clos (délai de clôture par défaut : 5 jours).

```gherkin
# language: fr
Fonctionnalité: Date d'ouverture de l'inventaire repris

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »

  Scénario: EF-59 — Le stock repris entre au bilan du jour d'ouverture saisi
    Étant donné « administratrice de l'ouverture » a effectué « l'ouverture d'il y a deux jours » du jeu « date-ouverture »
    Et « administratrice de l'ouverture » a effectué « l'application du lot » du jeu « reprise-inventaire »
    Quand « administratrice de l'ouverture » effectue « le bilan du jour d'ouverture » du jeu « date-ouverture »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].entrees.quantite » vaut « 36.0 »
    Et le champ « $.elements[0].entrees.valeur » vaut « 180.0 »
    Quand « administratrice de l'ouverture » effectue « le bilan d'avant l'ouverture » du jeu « date-ouverture »
    Alors le champ « $.total » vaut « 0 »
    Quand « administratrice de l'ouverture » effectue « le bilan d'après l'ouverture » du jeu « date-ouverture »
    Alors le champ « $.total » vaut « 0 »

  Scénario: EF-59 — Le même fichier rechargé à une autre date ne double pas le stock
    Étant donné « administratrice de l'ouverture » a effectué « l'ouverture d'il y a deux jours » du jeu « date-ouverture »
    Et « administratrice de l'ouverture » a effectué « l'application du lot » du jeu « reprise-inventaire »
    Et « administratrice de l'ouverture » a effectué « la même ouverture datée d'hier » du jeu « date-ouverture »
    Quand « administratrice de l'ouverture » effectue « l'application du lot » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.inchangees » vaut « 1 »
    Quand « administratrice de l'ouverture » effectue « le journal du camp » du jeu « reprise-inventaire »
    Alors le champ « $.total » vaut « 1 »

  Scénario: EF-59 — Une ouverture ne se date pas après un mouvement du site
    Étant donné « administratrice de l'ouverture » a effectué « l'ouverture d'il y a deux jours » du jeu « date-ouverture »
    Et « administratrice de l'ouverture » a effectué « l'application du lot » du jeu « reprise-inventaire »
    Et « administratrice de l'ouverture » a effectué « un complément daté d'hier » du jeu « date-ouverture »
    Quand « administratrice de l'ouverture » effectue « les lignes rejetées du lot » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].erreurs[0].colonne » vaut « site »
    Et le champ « $.elements[0].erreurs[0].code » vaut « inventaire.reprise.date-ouverture.posterieure »

  Scénario: EF-59 — Un complément du même jour d'ouverture est repris
    Étant donné « administratrice de l'ouverture » a effectué « l'ouverture d'il y a deux jours » du jeu « date-ouverture »
    Et « administratrice de l'ouverture » a effectué « l'application du lot » du jeu « reprise-inventaire »
    Et « administratrice de l'ouverture » a effectué « un complément du même jour » du jeu « date-ouverture »
    Quand « administratrice de l'ouverture » effectue « l'application du lot » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.appliquees » vaut « 1 »

  Plan du scénario: EF-59 — Une date d'ouverture refusée est nommée sur son champ
    Quand « administratrice de l'ouverture » effectue « <dépôt> » du jeu « date-ouverture »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « dateOuverture »
    Et le champ « $.erreurs[0].code » vaut « <code> »

    Exemples:
      | dépôt                          | code                                              |
      | une ouverture future           | inventaire.reprise.date-ouverture.future          |
      | une ouverture en période close | inventaire.reprise.date-ouverture.periode-close   |
      | des denrées datées             | integration.reprise.date-ouverture.sans-objet     |
```
