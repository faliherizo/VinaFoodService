# 74 — Avis d'alertes par courriel, sur consentement

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-47 (être avisé des alertes nouvelles) ; ENF-05 (minimisation, consentement révocable) ; ENF-11 (moindre privilège) — [VF-59](../../../docs/stories/VF-59.md) | [`canal-avis.json`](../resources/donnees/canal-avis.json), [`avis-alertes.json`](../resources/donnees/avis-alertes.json), [`lots-congelation.json`](../resources/donnees/lots-congelation.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesCanalAvis`, `EtapesAvisAlertes`, `EtapesLots`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le chef de cuisine, abonné aux alertes, peut recevoir en plus un court résumé par courriel à
l'adresse de son compte, s'il y consent explicitement ; il retire ce consentement d'un geste. Un passage d'émission lui vaut au plus
un courriel, et le tenant borne le nombre de courriels par personne et par 24 heures. Le courriel ne dit rien des alertes : il mène à
« Mes avis » (ADR 0186).

**Préparation.** Contexte du scénario 66 ; le chef de cuisine a un compte local d'adresse fictive. Les courriels préparés se lisent
dans la boîte d'envoi du socle (la tâche d'expédition est coupée en essai).

```gherkin
# language: fr
Fonctionnalité: Avis d'alertes par courriel, sur consentement

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « pilote » a effectué « les catalogues de l'inventaire désignés » du jeu « inventaire »
    Et « pilote » a effectué « les durées de conservation désignées » du jeu « lots-congelation »
    Et « chef de cuisine » a un compte local à l'adresse « chef-camp@exemple-fictif.example »
    Et « chef de cuisine » a effectué « mon abonnement à l'utilisation en priorité » du jeu « avis-alertes »
```

## Consentement et résumé (EF-47, ENF-05)

```gherkin
  Scénario: EF-47 — Avec son consentement, le chef reçoit un seul résumé dans sa langue, et un seul par alerte nouvelle
    Étant donné « chef de cuisine » a effectué « mon consentement au résumé en anglais » du jeu « canal-avis »
    Et la réception en lot « L-5001 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et la réception en lot « L-5002 » de « 10 kg de poulet » au « camp », périmant dans « 1 » jours
    Quand le passage des avis d'alertes a lieu
    Et le passage des avis d'alertes a lieu
    Alors un seul résumé par courriel est préparé, pour « chef-camp@exemple-fictif.example » en « en-CA »

  Scénario: ENF-05 — Sans consentement, les avis restent dans l'application
    Étant donné la réception en lot « L-5001 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Quand le passage des avis d'alertes a lieu
    Alors aucun résumé par courriel n'est préparé
    Et « chef de cuisine » effectue « mes avis non lus » du jeu « avis-alertes »
    Et le champ « $.nonLus » vaut « 1 »

  Scénario: ENF-05 — Le consentement retiré, plus aucun courriel
    Étant donné « chef de cuisine » a effectué « mon consentement au résumé en anglais » du jeu « canal-avis »
    Et « chef de cuisine » a effectué « le retrait de mon consentement » du jeu « canal-avis »
    Et la réception en lot « L-5001 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Quand le passage des avis d'alertes a lieu
    Alors aucun résumé par courriel n'est préparé
    Et « chef de cuisine » effectue « mon canal d'avis » du jeu « canal-avis »
    Et le champ « $.courriel » vaut « false »
    Et le champ « $.adresse » vaut « chef-camp@exemple-fictif.example »

  Scénario: ENF-05 — Le courriel sans case de consentement cochée est refusé
    Quand « chef de cuisine » effectue « ma demande de courriel sans consentement » du jeu « canal-avis »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].code » vaut « pilotage.avis.courriel.consentement-requis »

  Scénario: EF-47 — Au-delà du plafond du tenant, les avis restent dans l'application
    Étant donné « pilote » a effectué « le plafond d'un courriel par jour » du jeu « canal-avis »
    Et « chef de cuisine » a effectué « mon consentement au résumé en anglais » du jeu « canal-avis »
    Et la réception en lot « L-5001 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et le passage des avis d'alertes a lieu
    Et la réception en lot « L-5002 » de « 10 kg de poulet » au « camp », périmant dans « 1 » jours
    Quand le passage des avis d'alertes a lieu
    Alors un seul résumé par courriel est préparé, pour « chef-camp@exemple-fictif.example » en « en-CA »
    Et « chef de cuisine » effectue « mes avis non lus » du jeu « avis-alertes »
    Et le champ « $.nonLus » vaut « 2 »
```

## Moindre privilège (ENF-11)

```gherkin
  Scénario: ENF-11 — Le plafond se règle dans ses bornes, et seulement par qui configure les alertes
    Quand « pilote » effectue « le plafond de trente courriels par jour » du jeu « canal-avis »
    Alors la réponse a le statut 400
    Et le champ « $.erreurs[0].champ » vaut « plafondQuotidien »
    Et « chef de cuisine » effectue « le plafond d'un courriel par jour » du jeu « canal-avis »
    Et la réponse a le statut 403
```
