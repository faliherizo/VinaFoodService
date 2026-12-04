# 24 — Prix et contrats

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-09 (prix par fournisseur et par période, chargement de listes de prix, contrôle des variations), EF-43 (contrats d'approvisionnement), ENF-05 (édition concurrente), ENF-24 (isolement) — [VF-03](../../../docs/stories/VF-03.md) | [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La gestion de contrats charge la liste de prix d'un fournisseur, en fichier, pour une date d'entrée en
vigueur. Chaque prix est conservé : un nouveau prix s'ajoute et l'ancien cesse d'être en vigueur la veille, sans jamais être
écrasé. Un fichier dont une ligne est illisible ou désigne un article inconnu est rejeté en entier, et son rapport dit quoi
corriger, ligne par ligne. Une hausse ou une baisse au-delà du seuil du tenant attend qu'une personne l'accepte ou la rejette en
donnant son motif. Les contrats d'approvisionnement nomment le fournisseur, la période, les sites desservis et les prix convenus.

**Préparation.** Tenant neuf par scénario ; la pilote crée les catalogues désignés du catalogue, le fournisseur Distribution Nord
et le camp ; la conseillère en alimentation crée la poitrine de poulet et son article DN-44120 ; la gestion de contrats charge
une première liste où le poulet vaut 89,50 $, il y a 30 jours.

```gherkin
# language: fr
Fonctionnalité: Prix et contrats

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le fournisseur Distribution Nord » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « l'article DN-44120 du fournisseur » du jeu « catalogue »
    Et « gestionnaire de contrats » a effectué « la première liste de prix » du jeu « prix-contrats »
```

## Listes de prix et période de vigueur (EF-09)

```gherkin
  Scénario: EF-09 — Une liste sans écart notable est appliquée et versionnée
    Quand « gestionnaire de contrats » effectue « la lecture de la première liste » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « APPLIQUEE »
    Et le champ « $.nombreLignes » vaut « 1 »
    Et l'en-tête « ETag » vaut « "0" »

  Scénario: EF-09 — Un nouveau prix clôt la période de l'ancien la veille de son entrée en vigueur
    Étant donné « gestionnaire de contrats » a effectué « la liste qui fait varier le poulet » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « la lecture de la première liste » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.finVigueur » vaut « ${aujourdhui-3} »

  Scénario: EF-09 — Une variation au-delà du seuil attend l'examen, avec l'ancien prix et l'écart
    Étant donné « gestionnaire de contrats » a effectué « la liste qui fait varier le poulet » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « les lignes en quarantaine » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].codeProduit » vaut « DN-44120 »
    Et le champ « $.elements[0].ancienPrix » vaut « 89.5 »
    Et le champ « $.elements[0].variation » vaut « 27.3 »

  Scénario: EF-09 — Le prix accepté entre en vigueur et la liste devient appliquée
    Étant donné « gestionnaire de contrats » a effectué « la liste qui fait varier le poulet » du jeu « prix-contrats »
    Et « gestionnaire de contrats » a effectué « l'acceptation du prix du poulet » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « la lecture de la seconde liste » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « APPLIQUEE »
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-09 — Un rejet exige son motif
    Étant donné « gestionnaire de contrats » a effectué « la liste qui fait varier le poulet » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « le rejet du prix du poulet sans motif » du jeu « prix-contrats »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « tarification.ligne.motif-invalide »

  Scénario: EF-09 — Un seuil plus large laisse passer la même hausse
    Étant donné « gestionnaire de contrats » a effectué « le seuil porté à 30 % » du jeu « prix-contrats »
    Et « gestionnaire de contrats » a effectué « la liste qui fait varier le poulet » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « la lecture de la seconde liste » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « APPLIQUEE »
```

## Fichier rejeté et quarantaine (EF-09)

```gherkin
  Scénario: EF-09 — Un code inconnu ou une formule rejette la liste entière, avec un rapport par ligne
    Étant donné « gestionnaire de contrats » a effectué « une liste au code inconnu et à la formule » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « les lignes de la liste rejetée » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].erreurs[0].code » vaut « tarification.ligne.article-inconnu »
    Et le champ « $.elements[1].erreurs[0].code » vaut « integration.ligne.formule »

  Scénario: EF-09 — La quarantaine compte les listes rejetées et les prix à examiner
    Étant donné « gestionnaire de contrats » a effectué « une liste au code inconnu et à la formule » du jeu « prix-contrats »
    Et « gestionnaire de contrats » a effectué « la liste qui fait varier le poulet » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « le résumé de la quarantaine » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.listesRejetees » vaut « 1 »
    Et le champ « $.lignesEnQuarantaine » vaut « 1 »

  Scénario: EF-09 — Un fichier sans ligne de données est refusé
    Quand « gestionnaire de contrats » effectue « un fichier vide » du jeu « prix-contrats »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « fichier » avec le code « integration.fichier.vide »
```

## Contrats d'approvisionnement (EF-43)

```gherkin
  Scénario: EF-43 — Le contrat nomme son fournisseur, ses sites et ses prix convenus
    Étant donné « gestionnaire de contrats » a effectué « le contrat CA-2026-014 » du jeu « prix-contrats »
    Et « gestionnaire de contrats » a effectué « le prix convenu du poulet » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « la lecture du contrat » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.numero » vaut « CA-2026-014 »
    Et le champ « $.etat » vaut « EN_VIGUEUR »
    Et le champ « $.siteIds[0] » vaut « ${camp} »
    Et le champ « $.prixConvenus[0].codeProduit » vaut « DN-44120 »

  Scénario: EF-43 — Un numéro de contrat déjà utilisé est refusé
    Étant donné « gestionnaire de contrats » a effectué « le contrat CA-2026-014 » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « le contrat CA-2026-014 » du jeu « prix-contrats »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « tarification.contrat.numero-deja-utilise »

  Scénario: EF-43 — Un contrat dessert au moins un site
    Quand « gestionnaire de contrats » effectue « un contrat sans site » du jeu « prix-contrats »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « siteIds » avec le code « tarification.contrat.sites-requis »
```

## Édition concurrente, refus et isolement (ENF-05, ENF-24)

```gherkin
  Scénario: ENF-05 — Un second examen parti de la même version est refusé
    Étant donné « gestionnaire de contrats » a effectué « la liste qui fait varier le poulet » du jeu « prix-contrats »
    Et « gestionnaire de contrats » a effectué « le rejet du prix du poulet » du jeu « prix-contrats »
    Quand « gestionnaire de contrats » effectue « l'acceptation du prix du poulet » du jeu « prix-contrats »
    Alors la réponse a le statut 409

  Scénario: ENF-24 — La liste de prix d'un tenant est introuvable depuis un autre
    Quand « gestionnaire de contrats » d'un autre tenant effectue « la lecture de la première liste » du jeu « prix-contrats »
    Alors la réponse a le statut 404

  Scénario: La conseillère en alimentation consulte les prix mais n'en charge pas
    Quand « conseillère en alimentation » effectue « la liste qui fait varier le poulet » du jeu « prix-contrats »
    Alors la réponse a le statut 403

  Scénario: Sans permission de la tarification, les listes sont refusées
    Quand « lectrice des référentiels » effectue « la liste des listes de prix » du jeu « prix-contrats »
    Alors la réponse a le statut 403
```
