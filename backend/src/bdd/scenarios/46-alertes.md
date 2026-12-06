# 46 — Alertes métier configurables : utiliser en priorité, date limite, inventaire critique, accusés, seuils

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-47 (alertes : produits à utiliser en priorité, date limite, surplus, inventaire critique, écarts ; seuils configurables) — [VF-14](../../../docs/stories/VF-14.md) ; ENF-12 (lecture de tous les sites en une fois) — [VF-34b](../../../docs/stories/VF-34b.md) | [`alertes.json`](../resources/donnees/alertes.json), [`lots-congelation.json`](../resources/donnees/lots-congelation.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesLots`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le chef de cuisine voit, pour les sites de sa portée, ce qui demande son attention : les produits à
utiliser en priorité, les dates limites dépassées ou imminentes, les surplus disponibles, les denrées sous leur niveau critique et
les écarts significatifs. Chaque alerte publie ses facteurs (lot, échéance, seuil appliqué, quantité) et le lien de l'écran où
agir (ADR 0104). Les alertes sont **calculées à la lecture** à partir des ports publiés des modules sources (ADR 0149) ; un accusé
(vue, ou traitée avec un motif) s'ajoute sans jamais rien effacer (ADR 0150). Les seuils et l'activation de chaque type sont des
**données du tenant**, versionnées, réglées par l'administration (ADR 0005).

**Préparation.** Tenant neuf par scénario, paramètres par défaut (version 0 : utiliser en priorité à 3 jours, date limite à
1 jour, surplus à 1 portion, marge d'inventaire critique à 20 %, écart à 10 %) ; le camp ; la poitrine de poulet (unité
principale kg) ; les catalogues de l'inventaire et les durées de conservation désignés (contexte du scénario 38).

```gherkin
# language: fr
Fonctionnalité: Alertes métier configurables

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « pilote » a effectué « les catalogues de l'inventaire désignés » du jeu « inventaire »
    Et « pilote » a effectué « les durées de conservation désignées » du jeu « lots-congelation »
```

## Alertes calculées et expliquées (EF-47)

```gherkin
  Scénario: EF-47 — Un lot qui périme dans deux jours est à utiliser en priorité, avec ses facteurs et son lien
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Quand « chef de cuisine » effectue « les alertes du camp » du jeu « alertes »
    Alors la réponse a le statut 200
    Et le champ « $.alertes.total » vaut « 1 »
    Et le champ « $.alertes.elements[0].type » vaut « UTILISER_EN_PRIORITE »
    Et le champ « $.alertes.elements[0].gravite » vaut « INFORMATION »
    Et le champ « $.alertes.elements[0].etat » vaut « NOUVELLE »
    Et le champ « $.alertes.elements[0].echeance » vaut « ${aujourdhui+2} »
    Et le champ « $.alertes.elements[0].facteurs[0].code » vaut « PEREMPTION »
    Et le champ « $.alertes.elements[0].facteurs[1].valeur » vaut « 2 »
    Et le champ « $.alertes.elements[0].lien.ecran » vaut « LOTS »
    Et le champ « $.indisponibles » compte 0 élément

  Scénario: EF-47 — Un type désactivé par l'administration ne produit plus d'alerte
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « pilote » a effectué « la désactivation de l'utilisation en priorité » du jeu « alertes »
    Quand « chef de cuisine » effectue « les alertes du camp » du jeu « alertes »
    Alors la réponse a le statut 200
    Et le champ « $.alertes.total » vaut « 0 »

  Scénario: EF-47 — Une denrée au niveau critique fixé pour le site est critique, avec le niveau appliqué
    Étant donné la réception en lot « L-4473 » de « 10 kg de poulet » au « camp », périmant dans « 30 » jours
    Et « pilote » a effectué « le niveau critique de 20 kg de poulet au camp » du jeu « alertes »
    Quand « chef de cuisine » effectue « les alertes du camp » du jeu « alertes »
    Alors la réponse a le statut 200
    Et le champ « $.alertes.total » vaut « 1 »
    Et le champ « $.alertes.elements[0].type » vaut « INVENTAIRE_CRITIQUE »
    Et le champ « $.alertes.elements[0].gravite » vaut « CRITIQUE »
    Et le champ « $.alertes.elements[0].facteurs[1].code » vaut « NIVEAU_CRITIQUE »
    Et le champ « $.alertes.elements[0].facteurs[1].valeur » vaut « 20 »
    Et le champ « $.alertes.elements[0].lien.ecran » vaut « INVENTAIRE »
```

## Accusés de lecture et de traitement (EF-47)

```gherkin
  Scénario: EF-47 — Une alerte traitée avec un motif quitte la liste courante, sans rien effacer
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « les alertes du camp » du jeu « alertes »
    Et « chef de cuisine » a effectué « l'accusé de lecture de l'alerte » du jeu « alertes »
    Et « chef de cuisine » a effectué « le traitement motivé de l'alerte » du jeu « alertes »
    Quand « chef de cuisine » effectue « les alertes traitées du camp » du jeu « alertes »
    Alors la réponse a le statut 200
    Et le champ « $.alertes.total » vaut « 1 »
    Et le champ « $.alertes.elements[0].etat » vaut « TRAITEE »

  Scénario: EF-47 — Traiter une alerte exige un motif
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « les alertes du camp » du jeu « alertes »
    Quand « chef de cuisine » effectue « le traitement de l'alerte sans motif » du jeu « alertes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « pilotage.alerte.motif-requis »
```

## Seuils, droits et portée (EF-47)

```gherkin
  Scénario: EF-47 — L'administration lit les paramètres par défaut, à la version 0
    Quand « pilote » effectue « les paramètres des alertes » du jeu « alertes »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.reglages » compte 6 éléments
    Et le champ « $.niveaux » compte 0 élément

  Scénario: EF-47 — Un seuil hors de ses bornes est refusé, champ par champ
    Quand « pilote » effectue « un seuil hors bornes » du jeu « alertes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « reglages[0].seuil » avec le code « pilotage.alertes.seuil-invalide »

  Scénario: EF-47 — Aucun remplacement aveugle des paramètres
    Quand « pilote » effectue « un remplacement sans version » du jeu « alertes »
    Alors la réponse a le statut 428

  Scénario: EF-47 — Le chef lit les alertes mais ne règle pas les seuils
    Quand « chef de cuisine » effectue « les paramètres des alertes » du jeu « alertes »
    Alors la réponse a le statut 403

  Scénario: EF-47 — L'administration cherche une denrée à qui fixer un niveau critique
    Quand « pilote » effectue « la recherche de la denrée poulet » du jeu « alertes »
    Alors la réponse a le statut 200
    Et le champ « $[0].nom » vaut « Poitrine de poulet désossée »

  Scénario: EF-47 — Une gravité inconnue est refusée
    Quand « chef de cuisine » effectue « les alertes d'une gravité inconnue » du jeu « alertes »
    Alors la réponse a le statut 400

  Scénario: EF-47 — Un site hors de la portée n'existe pas
    Quand « chef de cuisine » effectue « les alertes d'un site inconnu » du jeu « alertes »
    Alors la réponse a le statut 404
```

## Tous les sites en une lecture (ENF-12, VF-34b)

Chaque source est lue une fois pour tous les sites lisibles, dans une seule transaction en lecture seule, puis ses lignes sont
regroupées par site (ADR 0163) : le résultat est celui d'une lecture site par site, en un nombre de requêtes qui ne croît plus avec
le nombre de sites.

```gherkin
  Scénario: ENF-12 — Les alertes de tous les sites se lisent en une fois, chaque site avec les siennes
    Étant donné « pilote » a effectué « le chantier » du jeu « cout-de-revient »
    Et la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et la réception en lot « L-4480 » de « 6 kg de poulet » au « chantier », périmant dans « 1 » jours
    Quand « chef de cuisine » effectue « les alertes de tous les sites » du jeu « alertes »
    Alors la réponse a le statut 200
    Et le champ « $.alertes.total » vaut « 2 »
    Et le champ « $.sites » compte 2 éléments
    Et le champ « $.indisponibles » compte 0 élément
```
