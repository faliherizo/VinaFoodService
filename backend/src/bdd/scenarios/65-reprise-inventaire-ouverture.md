# 65 — Reprise de l'inventaire d'ouverture : entrées reprises au coût repris, rejeu sans doublon, site déjà exploité refusé

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-59 (reprise des données existantes, dont les inventaires), EF-33 (inventaire théorique), ENF-11 (moindre privilège) — [VF-49](../../../docs/stories/VF-49.md), [ADR 0136](../../../docs/adr/0136-reprise-des-donnees-cibles-publiees-par-les-modules-lots-rejouables.md) | [`reprise-inventaire.json`](../resources/donnees/reprise-inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesRequetes`, `EtapesInventaire`, `EtapesCommunes` |

**Ce que le client attend.** À l'implantation, l'administration reprend le stock de chaque site : site, denrée, quantité, unité et
coût, et au besoin lieu, numéro de lot et péremption. Le lot validé n'écrit rien ; appliqué, il devient une entrée « reprise » par
ligne, au coût repris ; rejoué, il ne double jamais le stock. Un site dont l'exploitation a commencé (réception, production,
ajustement…) n'accepte plus d'inventaire d'ouverture : son stock se corrige par une prise d'inventaire.

**Préparation.** Tenant neuf par scénario ; catalogues des catégories et des unités désignés (KG, CAISSE) ; le camp Nord
(`CAMP-NORD`) ; la poitrine de poulet (`PRO-0001`, kg). L'administratrice de l'ouverture détient `integration.reprendre` et
l'écriture de l'inventaire ; l'administratrice de la reprise (scénario 40) n'écrit pas l'inventaire.

```gherkin
# language: fr
Fonctionnalité: Reprise de l'inventaire d'ouverture

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »

  Scénario: EF-59 — L'inventaire d'ouverture a son gabarit bilingue
    Quand « administratrice de l'ouverture » effectue « les types repris » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $[3].type » vaut « inventaire-ouverture »
    Quand « administratrice de l'ouverture » effectue « le gabarit anglais de l'ouverture » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et l'en-tête « Content-Disposition » vaut « attachment; filename="gabarit-inventaire-ouverture.csv" »

  Scénario: EF-59 — Le lot appliqué entre le stock repris au coût repris ; rejoué, il ne le double pas
    Étant donné « administratrice de l'ouverture » a effectué « le lot d'ouverture du camp » du jeu « reprise-inventaire »
    Quand « administratrice de l'ouverture » effectue « l'application du lot » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.appliquees » vaut « 1 »
    Quand « administratrice de l'ouverture » effectue « le rejeu du lot » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.inchangees » vaut « 1 »
    Quand « administratrice de l'ouverture » effectue « l'inventaire du camp » du jeu « reprise-inventaire »
    Alors le champ « $.elements[0].theorique » vaut « 36.0 »
    Et le champ « $.elements[0].valeur » vaut « 180.0 »
    Quand « administratrice de l'ouverture » effectue « le journal du camp » du jeu « reprise-inventaire »
    Alors le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].origine.type » vaut « REPRISE »

  Scénario: EF-59 — Une ligne fautive nomme sa colonne et n'écrit rien
    Étant donné « administratrice de l'ouverture » a effectué « un lot à l'unité inconnue » du jeu « reprise-inventaire »
    Quand « administratrice de l'ouverture » effectue « les lignes rejetées du lot » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].erreurs[0].colonne » vaut « unite »
    Et le champ « $.elements[0].erreurs[0].code » vaut « inventaire.reprise.unite-inconnue »
    Quand « administratrice de l'ouverture » effectue « le journal du camp » du jeu « reprise-inventaire »
    Alors le champ « $.total » vaut « 0 »

  Scénario: EF-59 — Un site déjà exploité refuse l'inventaire d'ouverture
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Et « administratrice de l'ouverture » a effectué « le lot d'ouverture du camp » du jeu « reprise-inventaire »
    Quand « administratrice de l'ouverture » effectue « les lignes rejetées du lot » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].erreurs[0].colonne » vaut « site »
    Et le champ « $.elements[0].erreurs[0].code » vaut « inventaire.reprise.site-en-exploitation »

  Scénario: ENF-11 — Sans l'écriture de l'inventaire, le site est inconnu
    Étant donné « administratrice de la reprise » a effectué « le lot d'ouverture du camp » du jeu « reprise-inventaire »
    Quand « administratrice de la reprise » effectue « les lignes rejetées du lot » du jeu « reprise-inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].erreurs[0].colonne » vaut « site »
    Et le champ « $.elements[0].erreurs[0].code » vaut « inventaire.reprise.site-inconnu »
```
