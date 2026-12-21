# 75 — Prix facturé hors du prix convenu : sixième contrôle de cohérence, réglé en pourcentage et en montant de la ligne

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-63 (contrôles de cohérence), EF-43 (prix facturés contre prix convenus) — [VF-60](../../../docs/stories/VF-60.md) | [`prix-factures-anomalies.json`](../resources/donnees/prix-factures-anomalies.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Une ligne de facture dont le prix s'écarte du prix convenu avec le fournisseur paraît parmi les
anomalies que la gestionnaire examine. Le contrôle est actif par défaut ; l'administration règle ce qui est toléré : un pourcentage
du prix convenu (2 % par défaut, élargi par la tolérance du contrat) **et** un montant sur la ligne (0 par défaut), chacun dans ses
bornes, sur la version lue (ADR 0187). Le rapprochement d'une facture réelle et ses facteurs sont vérifiés par l'essai d'intégration
`PrixFacturesHorsConvenuControllerTest` (réception attestée et contrat requis).

```gherkin
# language: fr
Fonctionnalité: Prix facturé hors du prix convenu

  Contexte:
    Étant donné un tenant inscrit

  Scénario: EF-63 — Le contrôle du prix facturé est au catalogue, actif, réglé en pourcentage puis en montant
    Quand « pilote » effectue « les paramètres des anomalies » du jeu « prix-factures-anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.reglages[8].type » vaut « PRIX_FACTURE_HORS_CONVENU »
    Et le champ « $.reglages[8].actif » vaut « true »
    Et le champ « $.reglages[8].seuil.unite » vaut « POURCENTAGE »
    Et le champ « $.reglages[8].seuil.parDefaut » vaut « 2 »
    Et le champ « $.reglages[8].fenetre.unite » vaut « MONTANT »
    Et le champ « $.reglages[8].fenetre.maximum » vaut « 10000 »

  Scénario: EF-63 — L'administration règle les deux tolérances du prix facturé, sur la version lue
    Quand « pilote » effectue « une tolérance de 3 % et de 25 sur la ligne » du jeu « prix-factures-anomalies »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-63 — Une tolérance en montant hors de ses bornes est refusée et nommée comme un montant
    Quand « pilote » effectue « une tolérance en montant hors bornes » du jeu « prix-factures-anomalies »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « reglages[0].fenetre » avec le code « pilotage.anomalies.montant-invalide »
```
