# Documentation VinaFoodService

VinaFoodService est la solution SaaS de **gestion des services alimentaires** de Vina IT Solution inc. : recettes standardisées
et coût de revient, cycles et menus, prévision, catalogue et prix fournisseurs, commandes et réceptions sur tablette hors ligne,
inventaire, pertes, information financière, rapports. Elle reprend le **socle** de VinaMedic ([ADR 0100](adr/0100-socle-repris-de-vinamedic.md)) ;
les modules de santé n'en font pas partie.

Toute la documentation est en **français**, en Markdown, versionnée avec le code : elle change dans le même changement que ce
qu'elle décrit (exigence ENF-22). Les documents marqués *généré* se régénèrent par une commande et sont vérifiés en CI.

## Utiliser

| Besoin | Document |
|---|---|
| Ce qu'apporte chaque évolution | [Notes de version](notes-de-version.md) |
| Écrans : rôle, contenu, états, accessibilité (24 fiches, 40 maquettes) | [Maquettes des écrans](maquettes/README.md) |
| Aide dans l'application | Aide contextuelle de chaque écran (contenu de l'éditeur, complément du tenant : [ADR 0029](adr/0029-aide-contextuelle-contenu-editeur-et-complement-du-tenant.md)) |
| Se connecter à l'application en local (utilisateurs de démonstration, session, dépannage) | [connexion-demonstration.md](connexion-demonstration.md) |
| Vocabulaire du domaine | [Glossaire](glossaire.md) |

## Comprendre la solution

| Besoin | Document |
|---|---|
| Architecture logicielle (modules, paquets, règles exécutables, contrat d'API, portes) | [architecture/02-architecture-logicielle.md](architecture/02-architecture-logicielle.md) |
| Composantes tierces, licences, nomenclature logicielle (SBOM) | [architecture/composantes-tierces.md](architecture/composantes-tierces.md) |
| **Dictionnaire de données** (*généré* : tables, colonnes, clés, RLS, API et écrans reliés, exigences servies) | [dictionnaire-donnees/](dictionnaire-donnees/README.md) |
| Contrat d'API (OpenAPI 3.1, *généré* du code) | [api/openapi.json](api/openapi.json) |
| Où va chaque classe | [architecture/06-guide-ddd-clean-cqrs.md](architecture/06-guide-ddd-clean-cqrs.md) |
| Design, UX et accessibilité (WCAG 2.2 AA, SGQRI 008 3.0) | [architecture/03-design-ux-accessibilite.md](architecture/03-design-ux-accessibilite.md) |
| Décisions d'architecture (ADR) | [adr/](adr/README.md) |
| Normes de développement | [normes/04-normes-de-developpement.md](normes/04-normes-de-developpement.md) |
| Carnet des stories et fiches | [stories/](stories/README.md) |

## Exploiter

| Besoin | Document |
|---|---|
| **Lieux des données** par environnement (production, essais, sauvegardes, relève, tiers) | [exploitation/lieux-des-donnees.md](exploitation/lieux-des-donnees.md) |
| Infrastructure (Terraform AWS, ca-central-1 et ca-west-1) | [`infra/`](../infra/README.md) |
| Plan de relève (scénarios, bascule, retour à la normale) | [exploitation/plan-de-releve.md](exploitation/plan-de-releve.md) |
| Exercice de relève annuel et compte rendu type | [exploitation/exercice-de-releve.md](exploitation/exercice-de-releve.md) |
| Catalogue des alertes d'exploitation (CloudWatch, Prometheus, avis au client) | [exploitation/catalogue-alertes.md](exploitation/catalogue-alertes.md) |
| Surveillance préventive (règles Prometheus) | [exploitation/surveillance-preventive.md](exploitation/surveillance-preventive.md) |
| Pannes et déficiences : sévérités S1-S4, escalade, communication | [exploitation/procedure-severites.md](exploitation/procedure-severites.md) |
| Billetterie | [exploitation/billetterie.md](exploitation/billetterie.md) |
| Performance : SLI, SLO, SLA ; projet JMeter | [performance/sli-slo-sla.md](performance/sli-slo-sla.md) · [tir de charge ENF-12](performance/rapport-tir-charge-enf12.md) · [`perf/`](../perf/README.md) |

## Sécurité

| Besoin | Document |
|---|---|
| Politique de sécurité, rôles et responsabilités (dont le responsable de la sécurité), responsabilités partagées | [securite/politique-de-securite.md](securite/politique-de-securite.md) |
| Cadre de contrôles (SOC 2, ISO/IEC 27001), preuves et état | [securite/cadre-de-controles.md](securite/cadre-de-controles.md) |
| Registre des risques | [securite/registre-des-risques.md](securite/registre-des-risques.md) |
| Plan SOC 2 Type 1 puis Type 2 | [securite/plan-soc2.md](securite/plan-soc2.md) |
| Fournisseur d'identité OIDC | [securite/oidc.md](securite/oidc.md) |
| Projet de tests d'intrusion | [`pentest/`](../pentest/README.md) |

## Reprendre le travail

[REPRISE-SESSION.md](REPRISE-SESSION.md) : état courant et prochaines étapes. Le dossier d'analyse du besoin, les rapports de tests
d'intrusion et les dossiers de réponse restent sur le poste de l'équipe, hors du dépôt public.

## Régénérer les documents générés

```bash
python3 scripts/generer_dictionnaire_donnees.py               # dictionnaire de données
python3 scripts/generer_dictionnaire_donnees.py --verifier    # porte de la CI : échoue s'il n'est plus à jour
python3 -m unittest discover -s scripts/tests                 # essais du générateur
cd backend && ./mvnw verify -Dopenapi.regenerer=true          # contrat d'API
```
