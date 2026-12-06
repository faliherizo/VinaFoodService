# 40 — Reprise des données : gabarits, lot validé sans rien écrire, rapport par ligne et par champ, application rejouable

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-59 (reprise des données existantes : gabarits, validation, rapport d'erreurs, lots rejouables), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-29](../../../docs/stories/VF-29.md), [ADR 0136](../../../docs/adr/0136-reprise-des-donnees-cibles-publiees-par-les-modules-lots-rejouables.md) | [`reprise.json`](../resources/donnees/reprise.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** À l'implantation, l'administration reprend ses données existantes par fichiers : elle télécharge le
gabarit d'un type de données (en-tête en français ou en anglais), dépose un lot qui est validé ligne par ligne **sans rien
écrire**, lit un rapport qui nomme pour chaque ligne la colonne fautive et quoi corriger, puis applique le lot. Rejouer un lot,
ou déposer de nouveau le même fichier, ne crée aucun doublon. Seule l'administration, sur tout le tenant, reprend des données.

**Préparation.** Tenant neuf par scénario ; la pilote crée et désigne les catalogues des catégories et des unités du jeu
« catalogue ». L'administratrice de la reprise détient `integration.lire`, `integration.reprendre` et l'écriture du catalogue.

```gherkin
# language: fr
Fonctionnalité: Reprise des données

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »

  Scénario: EF-59 — Les types repris et leur gabarit bilingue
    Quand « administratrice de la reprise » effectue « les types repris » du jeu « reprise »
    Alors la réponse a le statut 200
    Et le champ « $[0].type » vaut « denrees »
    Quand « administratrice de la reprise » effectue « le gabarit anglais des denrées » du jeu « reprise »
    Alors la réponse a le statut 200
    Et l'en-tête « Content-Disposition » vaut « attachment; filename="gabarit-denrees.csv" »

  Scénario: EF-59 — Un lot est validé ligne par ligne sans rien écrire
    Quand « administratrice de la reprise » effectue « le lot de denrées » du jeu « reprise »
    Alors la réponse a le statut 201
    Et le champ « $.etat » vaut « VALIDE_AVEC_ERREURS »
    Et le champ « $.lignes.aAppliquer » vaut « 1 »
    Et le champ « $.lignes.rejetees » vaut « 1 »
    Quand « administratrice de la reprise » effectue « la denrée reprise » du jeu « reprise »
    Alors le champ « $.elements » compte 0 élément

  Scénario: EF-59 — Le rapport nomme la ligne, la colonne et l'erreur
    Étant donné « administratrice de la reprise » a effectué « le lot de denrées » du jeu « reprise »
    Quand « administratrice de la reprise » effectue « les lignes rejetées du lot » du jeu « reprise »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].numero » vaut « 3 »
    Et le champ « $.elements[0].erreurs[0].colonne » vaut « categorie »
    Et le champ « $.elements[0].erreurs[0].code » vaut « catalogue.denree.categorie-inconnue »
    Quand « administratrice de la reprise » effectue « le rapport du lot » du jeu « reprise »
    Alors la réponse a le statut 200

  Scénario: EF-59 — Le lot appliqué écrit la denrée par le catalogue ; rejoué, il ne duplique rien
    Étant donné « administratrice de la reprise » a effectué « le lot de denrées » du jeu « reprise »
    Quand « administratrice de la reprise » effectue « l'application du lot » du jeu « reprise »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « APPLIQUE »
    Et le champ « $.lignes.appliquees » vaut « 1 »
    Et l'en-tête « ETag » vaut « "1" »
    Quand « administratrice de la reprise » effectue « le rejeu du lot » du jeu « reprise »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.inchangees » vaut « 1 »
    Et le champ « $.applications » vaut « 2 »
    Quand « administratrice de la reprise » effectue « la denrée reprise » du jeu « reprise »
    Alors le champ « $.elements » compte 1 élément

  Scénario: EF-59 — Un second dépôt du même fichier dit la denrée déjà présente
    Étant donné « administratrice de la reprise » a effectué « le lot de denrées » du jeu « reprise »
    Et « administratrice de la reprise » a effectué « l'application du lot » du jeu « reprise »
    Quand « administratrice de la reprise » effectue « un second lot identique » du jeu « reprise »
    Alors la réponse a le statut 201
    Et le champ « $.numero » vaut « 2 »
    Et le champ « $.lignes.inchangees » vaut « 1 »
    Et le champ « $.lignes.aAppliquer » vaut « 0 »

  Scénario: EF-59 — Une application sur une version dépassée est refusée
    Étant donné « administratrice de la reprise » a effectué « le lot de denrées » du jeu « reprise »
    Et « administratrice de la reprise » a effectué « l'application du lot » du jeu « reprise »
    Quand « administratrice de la reprise » effectue « l'application du lot » du jeu « reprise »
    Alors la réponse a le statut 409

  Scénario: EF-59 — Un fichier qui ne suit pas le gabarit est refusé entier
    Quand « administratrice de la reprise » effectue « un lot au gabarit d'une liste de prix » du jeu « reprise »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « fichier » avec le code « integration.fichier.entete »

  Scénario: EF-59 — Un type que nul module ne reprend est refusé
    Quand « administratrice de la reprise » effectue « un lot d'un type inconnu » du jeu « reprise »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « type » avec le code « integration.reprise.type-inconnu »

  Scénario: ENF-11 — Sans la permission de reprendre, le dépôt est refusé
    Quand « gestionnaire de contrats » effectue « le lot de denrées » du jeu « reprise »
    Alors la réponse a le statut 403

  Scénario: ENF-24 — Le lot d'un autre tenant est introuvable
    Étant donné « administratrice de la reprise » a effectué « le lot de denrées » du jeu « reprise »
    Quand « administratrice de la reprise » d'un autre tenant effectue « le lot » du jeu « reprise »
    Alors la réponse a le statut 404
```
