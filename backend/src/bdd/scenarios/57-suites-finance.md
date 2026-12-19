# 57 — Suites de la finance : reprise des imputations, rechargement complet, correspondance d'article vérifiée

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-51 (imputations budgétaires reprises par une file bornée, état lisible), EF-56 (rechargement complet d'un échange comptable ; correspondance d'article vérifiée), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-41](../../../docs/stories/VF-41.md), [ADR 0169](../../../docs/adr/0169-suites-finance-unicite-en-base-pieces-jointes-reprise-des-imputations.md) | [`budgets.json`](../resources/donnees/budgets.json), [`comptabilite.json`](../resources/donnees/comptabilite.json), [`partenaires.json`](../resources/donnees/partenaires.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Une imputation budgétaire qui échoue n'est pas perdue : elle entre dans une file de reprise, est
retentée un nombre borné de fois, puis abandonnée de façon visible ; la personne qui paramètre la finance la consulte par état et
la relance. L'administration des connecteurs peut recharger tout un échange comptable, et non seulement ce qui a changé depuis le
dernier chargement réussi, pour reprendre la quarantaine après avoir corrigé les correspondances ; un code d'article ne se relie
qu'à une denrée du catalogue du tenant.

**Préparation.** Tenant neuf par scénario ; la pilote inscrit le fournisseur Denrées du nord. La file de reprise est vide : un
échec d'imputation ne se provoque pas par l'API publique. Le passage planifié, l'abandon après le nombre maximal d'essais et la
relance d'une imputation abandonnée sont éprouvés par `RepriseImputationsTest`, `ImputationsEnEchecAdaptateurTest` et
`ImputationsEnRepriseControllerTest` ; l'unicité en base de la demande en cours par ligne facturée, les pièces jointes des demandes
et l'export CSV du contrôle des prix par `ControlePrixControllerTest` et `RegistresControlePrixAdaptateurTest` ; la source
« budget » des alertes par `AlertesPilotageControllerTest`.

```gherkin
# language: fr
Fonctionnalité: Suites de la finance

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le fournisseur Denrées du nord » du jeu « partenaires »

  Scénario: EF-51 — La file de reprise des imputations se consulte, vide, par état
    Quand « conseiller budgétaire » effectue « les imputations en reprise » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément
    Quand « conseiller budgétaire » effectue « les imputations abandonnées » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément

  Scénario: EF-51 — Un état de reprise inconnu est refusé et dit quel champ corriger
    Quand « conseiller budgétaire » effectue « un état d'imputation invalide » du jeu « budgets »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « etat » avec le code « finance.imputation.etat-invalide »

  Scénario: EF-51 — La relance d'une imputation inconnue est introuvable
    Quand « conseiller budgétaire » effectue « la relance d'une imputation inconnue » du jeu « budgets »
    Alors la réponse a le statut 404

  Scénario: ENF-11 — Sans la permission de paramétrer la finance, la file de reprise est refusée
    Quand « administratrice des connecteurs » effectue « les imputations en reprise » du jeu « budgets »
    Alors la réponse a le statut 403

  Scénario: EF-56 — Le rechargement complet reprend tout l'échange et remet en quarantaine les codes sans correspondance
    Étant donné « administratrice des connecteurs » a effectué « le connecteur financier de démonstration » du jeu « comptabilite »
    Et « administratrice des connecteurs » a effectué « le chargement des budgets » du jeu « comptabilite »
    Quand « administratrice des connecteurs » effectue « le rechargement complet des budgets » du jeu « comptabilite »
    Alors la réponse a le statut 200
    Et le champ « $.complet » vaut « true »
    Et le champ « $.compteurs.rejetees » vaut « 2 »
    Quand « administratrice des connecteurs » effectue « les chargements » du jeu « comptabilite »
    Alors le champ « $.elements » compte 2 éléments

  Scénario: EF-56 — Un code d'article ne se relie pas à une denrée absente du catalogue du tenant
    Quand « administratrice des connecteurs » effectue « un article relié à une denrée inconnue » du jeu « comptabilite »
    Alors la réponse a le statut 422
    Et le champ « $.code » vaut « integration.comptable.objet-interne-inconnu »

  Scénario: ENF-24 — La file de reprise d'un autre tenant ne montre rien de ce tenant
    Quand « conseiller budgétaire » d'un autre tenant effectue « les imputations en reprise » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément
```
