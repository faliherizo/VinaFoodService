# Documentation VinaFoodService

VinaFoodService est la solution SaaS de **gestion des services alimentaires** de Vina IT Solution inc. : recettes standardisées
et coût de revient, cycles et menus, prévision, catalogue et prix fournisseurs, commandes et réceptions sur tablette hors ligne,
inventaire, pertes, information financière, rapports. Elle reprend le **socle** de VinaMedic ([ADR 0100](adr/0100-socle-repris-de-vinamedic.md)) ;
les modules de santé n'en font pas partie.

## Le besoin : appel AM011681 (Hydro-Québec)

Dossier d'analyse : [AM011681_Dossier_Analyse/](AM011681_Dossier_Analyse/README.md) — à lire en premier :
[validation de l'appel](AM011681_Dossier_Analyse/01_analyse/03_validation_appel_offres.md). Carnet des stories :
[stories/](stories/README.md). Reprise : [REPRISE-SESSION.md](REPRISE-SESSION.md). Vocabulaire : [glossaire.md](glossaire.md).

## La solution : code, décisions, normes

| Besoin | Document |
|---|---|
| Architecture logicielle du code (modules livrés et à bâtir, paquets, règles exécutables, contrat d'API, portes) | [architecture/02-architecture-logicielle.md](architecture/02-architecture-logicielle.md) |
| Où va chaque classe | [architecture/06-guide-ddd-clean-cqrs.md](architecture/06-guide-ddd-clean-cqrs.md) |
| Design, UX et accessibilité (WCAG 2.2 AA, SGQRI 008 3.0) | [architecture/03-design-ux-accessibilite.md](architecture/03-design-ux-accessibilite.md) |
| **Maquettes des écrans** (système de design, navigation par rôle, 24 fiches, 40 SVG) : toute story d'interface les suit | [maquettes/](maquettes/README.md) |
| Normes de développement | [normes/04-normes-de-developpement.md](normes/04-normes-de-developpement.md) |
| Décisions d'architecture (ADR) | [adr/](adr/README.md) |
| Vocabulaire | [glossaire.md](glossaire.md) |
| Contrat d'API | [api/openapi.json](api/openapi.json) |

## Exploiter, éprouver, mesurer

| Besoin | Document |
|---|---|
| Reprendre le travail (état courant, prochaines étapes) | [REPRISE-SESSION.md](REPRISE-SESSION.md) |
| **Se connecter à l'application en local** (utilisateurs de démonstration, session, dépannage) | [connexion-demonstration.md](connexion-demonstration.md) |
| Fournisseur d'identité OIDC | [securite/oidc.md](securite/oidc.md) |
| Tests de pénétration (rapport hérité du socle, matrice de couverture, projet `pentest/`) | [securite/rapport-tests-penetration.md](securite/rapport-tests-penetration.md) · [matrice](securite/matrice-couverture-tests-penetration.md) · [`pentest/`](../pentest/README.md) |
| Performance (SLI, SLO, SLA ; projet JMeter) | [performance/sli-slo-sla.md](performance/sli-slo-sla.md) · [`perf/`](../perf/README.md) |
| Surveillance préventive (règles Prometheus) | [exploitation/surveillance-preventive.md](exploitation/surveillance-preventive.md) |
| Catalogue des alertes d'exploitation (CloudWatch, Prometheus, avis au client) | [exploitation/catalogue-alertes.md](exploitation/catalogue-alertes.md) |
| Pannes et déficiences : sévérités S1-S4, escalade, communication | [exploitation/procedure-severites.md](exploitation/procedure-severites.md) |
| Billetterie | [exploitation/billetterie.md](exploitation/billetterie.md) |
| Plan de relève (scénarios, bascule, retour à la normale) | [exploitation/plan-de-releve.md](exploitation/plan-de-releve.md) |
| Exercice de relève annuel et compte rendu type | [exploitation/exercice-de-releve.md](exploitation/exercice-de-releve.md) |
