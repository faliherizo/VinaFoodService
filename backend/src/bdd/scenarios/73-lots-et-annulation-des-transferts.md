# 73 — Lots dans les transferts et annulation d'un transfert en transit

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-54 (transactions intersites : traçabilité des lots transférés, retour d'un transfert en transit sans charge interne) — [VF-58](../../../docs/stories/VF-58.md) | [`finance.json`](../resources/donnees/finance.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`inventaire.json`](../resources/donnees/inventaire.json) | `EtapesLots`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le site qui envoie choisit les lots qui partent ; sans choix, ce qui périme le plus tôt part en
premier. Le site qui reçoit retrouve ces lots avec le numéro du fournisseur et la date de péremption, pour pouvoir suivre un
rappel jusqu'à lui. Un transfert encore en transit peut être annulé, avec un motif : ses quantités et ses lots reviennent au site
qui l'a envoyé, sans charge interne (ADR 0185). Un transfert déjà reçu ne s'annule plus.

**Préparation.** Contexte du scénario 39, sauf le stock du camp : deux lots de poulet reçus à 5,00 $ le kg, L-7301 (10 kg,
périmant dans 5 jours) et L-7302 (8 kg, périmant dans 20 jours). La lecture des lots transférables, triés du premier périmé au
dernier, retient l'identifiant du second sous `lotTardif`.

```gherkin
# language: fr
Fonctionnalité: Lots dans les transferts et annulation en transit

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « pilote » a effectué « la cafétéria » du jeu « finance »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « pilote » a effectué « les types de charge interne désignés » du jeu « finance »
    Et la réception en lot « L-7301 » de « 10 kg de poulet » au « camp », périmant dans « 5 » jours
    Et la réception en lot « L-7302 » de « 8 kg de poulet » au « camp », périmant dans « 20 » jours
    Et « chef de cuisine » a effectué « les lots transférables du poulet au camp » du jeu « finance »
```

## Lots choisis à l'envoi et reçus au site bénéficiaire (EF-54)

```gherkin
  Scénario: EF-54 — Les lots transférables vont du premier périmé au dernier
    Quand « chef de cuisine » effectue « les lots transférables du poulet au camp » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $[0].numero » vaut « L-7301 »
    Et le champ « $[1].numero » vaut « L-7302 »
    Et le champ « $[1].quantite » vaut « 8.0 »

  Scénario: EF-54 — Le transfert porte le lot choisi, avec son numéro de fournisseur
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet du lot tardif à la cafétéria » du jeu « finance »
    Quand « chef de cuisine » effectue « la lecture du transfert » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.lignes[0].lots[0].numero » vaut « L-7302 »
    Et le champ « $.lignes[0].lots[0].quantite » vaut « 6.0 »

  Scénario: EF-54 — La cafétéria reçoit le lot avec son numéro et sa péremption
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet du lot tardif à la cafétéria » du jeu « finance »
    Et « chef de cuisine » a effectué « la réception des 6 kg du lot tardif » du jeu « finance »
    Quand « chef de cuisine » effectue « les lots du poulet à la cafétéria » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $[0].numero » vaut « L-7302 »
    Et le champ « $[0].quantite » vaut « 6.0 »
    Et le champ « $[0].peremption » vaut « ${aujourdhui+20} »

  Scénario: EF-54 — Un lot ne cède pas plus que ce qu'il lui reste
    Quand « chef de cuisine » effectue « l'envoi de 9 kg de poulet pris au lot tardif » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « lignes[0].lots[0].quantite » avec le code « finance.transfert.lot-insuffisant »
```

## Annulation d'un transfert en transit (EF-54)

```gherkin
  Scénario: EF-54 — L'annulation motivée rend le lot au camp, sans charge interne
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet du lot tardif à la cafétéria » du jeu « finance »
    Et « chef de cuisine » a effectué « l'annulation motivée du transfert » du jeu « finance »
    Quand « chef de cuisine » effectue « les lots transférables du poulet au camp » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $[1].numero » vaut « L-7302 »
    Et le champ « $[1].quantite » vaut « 8.0 »

  Scénario: EF-54 — Le transfert annulé garde son motif et n'impute aucune charge
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet du lot tardif à la cafétéria » du jeu « finance »
    Et « chef de cuisine » a effectué « l'annulation motivée du transfert » du jeu « finance »
    Quand « chef de cuisine » effectue « la lecture du transfert » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.transfert.etat » vaut « ANNULE »
    Et le champ « $.actes.motifAnnulation » vaut « Camion en panne au départ »
    Et la réponse ne contient pas « montant »

  Scénario: EF-54 — Une annulation exige un motif
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet du lot tardif à la cafétéria » du jeu « finance »
    Quand « chef de cuisine » effectue « l'annulation du transfert sans motif » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « finance.transfert.motif-invalide »

  Scénario: EF-54 — Un transfert reçu ne s'annule plus
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet du lot tardif à la cafétéria » du jeu « finance »
    Et « chef de cuisine » a effectué « la réception des 6 kg du lot tardif » du jeu « finance »
    Quand « chef de cuisine » effectue « l'annulation du transfert reçu » du jeu « finance »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « finance.transfert.transition-invalide »
```

## Refus et isolement

```gherkin
  Scénario: EF-54 — Annuler un transfert exige la permission d'envoyer
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet du lot tardif à la cafétéria » du jeu « finance »
    Quand « commis de cuisine » effectue « l'annulation motivée du transfert » du jeu « finance »
    Alors la réponse a le statut 403

  Scénario: EF-54 — Un transfert d'un autre tenant ne s'annule pas
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet du lot tardif à la cafétéria » du jeu « finance »
    Quand « chef de cuisine » d'un autre tenant effectue « l'annulation motivée du transfert » du jeu « finance »
    Alors la réponse a le statut 404
```
