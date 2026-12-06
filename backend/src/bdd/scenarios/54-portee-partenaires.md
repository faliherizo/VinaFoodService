# 54 — Portée d'organisation : un fournisseur ne voit pas les autres partenaires du donneur d'ordre

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-24 (isolement à tous les niveaux), ENF-11 (moindre privilège), EF-52 (portée d'organisation) — [VF-35](../../../docs/stories/VF-35.md), [ADR 0101](../../../docs/adr/0101-portee-d-organisation-donneur-prestataire-fournisseur.md) | [`portee-partenaires.json`](../resources/donnees/portee-partenaires.json), [`portee-tarification.json`](../resources/donnees/portee-tarification.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La liste des organisations partenaires nomme les prestataires et les fournisseurs avec qui le donneur
d'ordre travaille : une information commerciale. Un utilisateur rattaché à un fournisseur n'y voit que sa propre organisation, jamais
ses concurrents ni les prestataires ; le donneur d'ordre les voit toutes. L'essai d'intrusion (VF-35) l'avait relevé : la liste était
entière pour toute personne qui lisait l'organisation.

**Préparation.** Tenant neuf par scénario. La pilote crée le fournisseur Distribution Nord, le camp, le fournisseur Viandes du sud et
un prestataire qui dessert le camp. La gestion de contrats, qui lit l'organisation, est rattachée à Distribution Nord.

```gherkin
# language: fr
Fonctionnalité: Portée d'organisation sur les organisations partenaires

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le fournisseur Distribution Nord » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « pilote » a effectué « le second fournisseur Viandes du sud » du jeu « portee-tarification »
    Et « pilote » a effectué « le prestataire qui dessert le camp » du jeu « portee-tarification »
    Et l'identifiant de « gestionnaire de contrats » est retenu sous « gestionnaire »
```

```gherkin
  Scénario: ENF-24 — Le fournisseur ne voit que sa propre organisation
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire à Distribution Nord » du jeu « portee-tarification »
    Quand « gestionnaire de contrats » effectue « la liste des organisations partenaires » du jeu « portee-partenaires »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 1 élément
    Et le champ « $[0].code » vaut « DIST »

  Scénario: EF-52 — Le donneur d'ordre voit tous ses partenaires
    Quand « pilote » effectue « la liste des organisations partenaires » du jeu « portee-partenaires »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 3 éléments
```
