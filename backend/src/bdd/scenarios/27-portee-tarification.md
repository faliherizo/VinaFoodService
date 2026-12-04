# 27 — Portée de la tarification : le fournisseur charge ses listes, le chef de site lit les prix de ses sites

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-09 (le fournisseur charge lui-même ses listes de prix), EF-52 (le prestataire voit les prix et contrats de ses sites), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-03b](../../../docs/stories/VF-03b.md), [ADR 0139](../../../docs/adr/0139-perimetre-de-la-tarification-fournisseur-et-sites.md) | [`portee-tarification.json`](../resources/donnees/portee-tarification.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Un fournisseur charge lui-même ses listes de prix et consulte leur contrôle, sans voir les listes
des autres fournisseurs, ni les contrats, ni modifier le seuil de variation. Un chef de site, employé d'un prestataire, lit les
prix des fournisseurs qui ont un contrat en cours sur un de ses sites, et ces contrats ; il ne charge ni n'examine rien. Le
périmètre se lit à chaque requête : il ne vient jamais du jeton.

**Préparation.** Tenant neuf par scénario. La pilote crée les catalogues désignés, le fournisseur Distribution Nord, le camp,
le fournisseur Viandes du sud et un prestataire qui dessert le camp depuis hier. La conseillère en alimentation crée la poitrine
de poulet et son article DN-44120. La gestion de contrats charge une première liste de Distribution Nord, il y a 30 jours,
puis est rattachée, selon le scénario, à Distribution Nord ou au prestataire.

```gherkin
# language: fr
Fonctionnalité: Portée de la tarification

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le fournisseur Distribution Nord » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « pilote » a effectué « le second fournisseur Viandes du sud » du jeu « portee-tarification »
    Et « pilote » a effectué « le prestataire qui dessert le camp » du jeu « portee-tarification »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « l'article DN-44120 du fournisseur » du jeu « catalogue »
    Et « gestionnaire de contrats » a effectué « la première liste de prix » du jeu « prix-contrats »
    Et l'identifiant de « gestionnaire de contrats » est retenu sous « gestionnaire »
```

## Le fournisseur (EF-09)

```gherkin
  Scénario: EF-09 — Le fournisseur voit ses listes de prix
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire à Distribution Nord » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « la liste des listes de prix » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément

  Scénario: ENF-24 — Le filtre sur un autre fournisseur rend une page vide
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire à Distribution Nord » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « les listes de Viandes du sud » du jeu « portee-tarification »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément

  Scénario: EF-09 — Le fournisseur charge sa propre liste de prix
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire à Distribution Nord » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « la liste de prix de Distribution Nord » du jeu « portee-tarification »
    Alors la réponse a le statut 201

  Scénario: ENF-11 — Le fournisseur ne charge pas la liste d'un autre fournisseur
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire à Distribution Nord » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « une liste de prix pour Viandes du sud » du jeu « portee-tarification »
    Alors la réponse a le statut 403
    Et la réponse est refusée avec le code « tarification.portee.refusee »

  Scénario: ENF-11 — Les contrats sont fermés au fournisseur
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire à Distribution Nord » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « la liste des contrats » du jeu « portee-tarification »
    Alors la réponse a le statut 403
    Et la réponse est refusée avec le code « tarification.portee.refusee »

  Scénario: ENF-11 — Le fournisseur ne modifie pas le seuil de variation
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire à Distribution Nord » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « le seuil porté à 30 % » du jeu « prix-contrats »
    Alors la réponse a le statut 403
    Et la réponse est refusée avec le code « tarification.portee.refusee »

  Scénario: Les références du fournisseur se limitent à lui
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire à Distribution Nord » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « les références de la tarification » du jeu « portee-tarification »
    Alors la réponse a le statut 200
    Et le champ « $.perimetre » vaut « FOURNISSEUR »
    Et le champ « $.fournisseurs » compte 1 élément
    Et le champ « $.sites » compte 0 élément
```

## Le chef de site d'un prestataire (EF-52)

```gherkin
  Scénario: EF-52 — Sans contrat sur ses sites, le chef de site ne voit aucune liste
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « la liste des listes de prix » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément

  Scénario: EF-52 — Le chef de site lit les prix des fournisseurs sous contrat sur son site
    Étant donné « gestionnaire de contrats » a effectué « le contrat CA-2026-014 » du jeu « prix-contrats »
    Et « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « la liste des listes de prix » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément

  Scénario: EF-52 — Le chef de site lit les contrats de son site
    Étant donné « gestionnaire de contrats » a effectué « le contrat CA-2026-014 » du jeu « prix-contrats »
    Et « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « la lecture du contrat » du jeu « prix-contrats »
    Alors la réponse a le statut 200
    Et le champ « $.numero » vaut « CA-2026-014 »

  Scénario: Les références du chef de site : son site et ses fournisseurs
    Étant donné « gestionnaire de contrats » a effectué « le contrat CA-2026-014 » du jeu « prix-contrats »
    Et « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « les références de la tarification » du jeu « portee-tarification »
    Alors la réponse a le statut 200
    Et le champ « $.perimetre » vaut « SITES »
    Et le champ « $.fournisseurs » compte 1 élément
    Et le champ « $.sites » compte 1 élément

  Scénario: ENF-11 — Le chef de site ne charge aucune liste
    Étant donné « gestionnaire de contrats » a effectué « le contrat CA-2026-014 » du jeu « prix-contrats »
    Et « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « la liste de prix de Distribution Nord » du jeu « portee-tarification »
    Alors la réponse a le statut 403
    Et la réponse est refusée avec le code « tarification.portee.refusee »
```
