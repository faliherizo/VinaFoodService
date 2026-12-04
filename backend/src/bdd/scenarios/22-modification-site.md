# 22 — Modification d'un site sous verrou optimiste ; fermeture qui termine les affectations

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-61 (paramètres de l'organisation), ENF-05 (intégrité des données de configuration), ENF-24 (isolement) — [VF-01d](../../../docs/stories/VF-01d.md), [ADR 0040](../../../docs/adr/0040-edition-concurrente-verrou-optimiste.md) | [`modification-site.json`](../resources/donnees/modification-site.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Un site change : il est renommé, rattaché à une autre région, sa capacité grandit, son fuseau
est corrigé. Deux administratrices qui le modifient en même temps ne s'écrasent pas : la seconde est refusée en nommant
l'autrice de la version courante. Un site fermé ne se modifie plus. Le fermer termine, à sa date de fermeture, les
affectations des prestataires qui y sont encore ouvertes ; il ne peut pas être fermé avant une affectation déjà prévue.

**Préparation.** Tenant neuf par scénario ; la pilote crée le camp du lac (version 0).

```gherkin
# language: fr
Fonctionnalité: Modification d'un site et fermeture qui termine les affectations

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp du lac » du jeu « modification-site »
```

## Modification sur la version lue (EF-61, ENF-05)

```gherkin
  Scénario: La lecture d'un site rend sa version
    Quand « gestionnaire de contrats » effectue « la lecture du camp » du jeu « modification-site »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.version » vaut « 0 »

  Scénario: EF-61 — Le site est renommé, rattaché à sa région, agrandi et change de fuseau
    Étant donné « pilote » a effectué « la région Nord » du jeu « modification-site »
    Quand « pilote » effectue « le camp agrandi dans la région Nord sur la version lue » du jeu « modification-site »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »
    Et « gestionnaire de contrats » effectue « la lecture du camp » du jeu « modification-site »
    Et le champ « $.nom » vaut « Camp du lac agrandi »
    Et le champ « $.regionId » vaut « ${region} »
    Et le champ « $.fuseau » vaut « America/Edmonton »
    Et le champ « $.capacite » vaut « 240 »
    Et le champ « $.code » vaut « CAMP-LAC »

  Scénario: ENF-05 — La seconde modification sur la même version est refusée en nommant l'autrice, et rien n'est écrit
    Étant donné « collègue de l'organisation » a effectué « le camp renommé sur la version lue » du jeu « modification-site »
    Et « collègue de l'organisation » se nomme « Bruno Gagnon » dans l'organisme
    Quand « pilote » effectue « le camp agrandi sur la version lue » du jeu « modification-site »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « commun.conflit.modification-concurrente »
    Et le champ « $.auteur » vaut « Bruno Gagnon »
    Et « gestionnaire de contrats » effectue « la lecture du camp » du jeu « modification-site »
    Et le champ « $.nom » vaut « Camp Boréal »

  Scénario: Après relecture, la modification est acceptée sur la version courante
    Étant donné « collègue de l'organisation » a effectué « le camp renommé sur la version lue » du jeu « modification-site »
    Quand « pilote » effectue « le camp agrandi sur la version relue » du jeu « modification-site »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "2" »

  Scénario: Une modification sans version lue est refusée
    Quand « pilote » effectue « le camp agrandi sans version lue » du jeu « modification-site »
    Alors la réponse a le statut 428
    Et le champ « $.code » vaut « commun.conflit.version-requise »

  Scénario: Un réglage invalide est refusé en nommant chaque champ
    Quand « pilote » effectue « le camp sans fuseau ni nom valable » du jeu « modification-site »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « nom » avec le code « organisation.nom-invalide »
    Et l'erreur nomme le champ « capacite » avec le code « organisation.capacite-invalide »
```

## Site fermé et affectations (EF-61)

```gherkin
  Scénario: Un site fermé ne se modifie plus
    Étant donné « pilote » a effectué « la fermeture du camp au 1er janvier 2031 » du jeu « modification-site »
    Quand « pilote » effectue « le camp agrandi après sa fermeture » du jeu « modification-site »
    Alors la réponse a le statut 422
    Et le champ « $.code » vaut « organisation.installation.fermee »

  Scénario: La fermeture du site termine l'affectation ouverte à sa date de fermeture
    Étant donné « pilote » a effectué « le prestataire Cuisine du lac » du jeu « modification-site »
    Et « pilote » a effectué « l'affectation ouverte du prestataire au camp » du jeu « modification-site »
    Quand « pilote » effectue « la fermeture du camp au 1er janvier 2031 » du jeu « modification-site »
    Alors la réponse a le statut 204
    Et « gestionnaire de contrats » effectue « les affectations du prestataire » du jeu « modification-site »
    Et le champ « $[0].fin » vaut « 2031-01-01 »
    Et le champ « $[0].estOuverte » vaut « false »

  Scénario: Un site ne se ferme pas avant une affectation déjà prévue
    Étant donné « pilote » a effectué « le prestataire Cuisine du lac » du jeu « modification-site »
    Et « pilote » a effectué « l'affectation ouverte du prestataire au camp » du jeu « modification-site »
    Quand « pilote » effectue « la fermeture du camp au 1er juin 2029 » du jeu « modification-site »
    Alors la réponse a le statut 422
    Et le champ « $.code » vaut « organisation.installation.affectations-au-dela »

  Scénario: Une affectation ne dépasse pas la fermeture prévue du site
    Étant donné « pilote » a effectué « la fermeture du camp au 1er janvier 2031 » du jeu « modification-site »
    Et « pilote » a effectué « le prestataire Cuisine du lac » du jeu « modification-site »
    Quand « pilote » effectue « l'affectation du prestataire au-delà de la fermeture » du jeu « modification-site »
    Alors la réponse a le statut 422
    Et le champ « $.code » vaut « organisation.affectation.apres-fermeture »

  Scénario: Une affectation qui s'achève à la fermeture prévue est acceptée
    Étant donné « pilote » a effectué « la fermeture du camp au 1er janvier 2031 » du jeu « modification-site »
    Et « pilote » a effectué « le prestataire Cuisine du lac » du jeu « modification-site »
    Quand « pilote » effectue « l'affectation du prestataire jusqu'à la fermeture » du jeu « modification-site »
    Alors la réponse a le statut 201
```

## Isolement et refus (ENF-24)

```gherkin
  Scénario: ENF-24 — Le site d'un tenant est introuvable depuis un autre
    Quand « pilote » d'un autre tenant effectue « le camp agrandi sur la version lue » du jeu « modification-site »
    Alors la réponse a le statut 404

  Scénario: La gestionnaire de contrats ne modifie pas un site
    Quand « gestionnaire de contrats » effectue « le camp agrandi sur la version lue » du jeu « modification-site »
    Alors la réponse a le statut 403
```
