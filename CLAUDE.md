# VinaFoodService — gestion des services alimentaires (Vina IT Solution inc.)

Solution SaaS **multi-tenant et multilingue** de gestion des services alimentaires pour les donneurs d'ordre qui nourrissent des
travailleurs sur des sites : résidences en territoire éloigné, camps, chantiers, cafétérias. Elle couvre :
- le bottin de recettes standardisées et le coût de revient ;
- les cycles et menus (non redondants, harmonieux, balancés) ;
- la prévision des présences et des quantités ;
- le catalogue, les prix fournisseurs, les commandes et réceptions (tablette hors ligne) ;
- l'inventaire, la congélation, les surplus et les pertes ;
- l'information financière, les rapports et les tableaux de bord.

Premier appel visé : un appel d'offres public québécois (« solution infonuagique SaaS pour une gestion automatisée des services
alimentaires »). Contrat de 5 ans + 5 options ; évaluation pondérée (technique et fonctionnel, puis coût complet, puis
développement durable).
- **Bloquant pour un produit neuf** : les exigences minimales 4 (implantation dans les 6 dernières années) et 5 (produits matures).
  La décision de soumissionner relève de la direction ([validation](docs/dossier-analyse/01_analyse/03_validation_appel_offres.md)).
- **Date de dépôt** : absente des documents, à relever sur la plateforme (Q-01).

**Reprendre le travail** : lire d'abord [docs/REPRISE-SESSION.md](docs/REPRISE-SESSION.md).

- Le socle est repris de VinaMedic ([ADR 0100](docs/adr/0100-socle-repris-de-vinamedic.md)) : paquet
  `ca.vinaitsolution.vinafoodservice`, préfixes `VINAFOOD_` et `vinafood`.
- Les modules de santé de VinaMedic (patient, parcours, laboratoire, pharmacie, microbiologie, consommation, decision, suivi,
  intervention, rapport, intégration HL7) **ne font pas partie** de VinaFoodService ; ne les recréez pas.

Références :
- **Origine de l'appel** : `3.2.x.y` exigence du devis et du cahier des réponses ; `EM-n` exigence minimale (éliminatoire) ;
  `CP §n` clause particulière ; `CI §n` clause infonuagique.
- **Exigences dérivées** : `EF-xx` (fonctionnelles), `ENF-xx` (non fonctionnelles), `ES-xx` (soumissionnaire),
  `EC-xx` (contractuelles).
- **Stories** : `VF-xx`.

En cas de doute, **l'appel fait foi sur le besoin**, **les ADR font foi sur la solution**.

## Lire avant d'écrire du code

| Sujet | Document |
|---|---|
| **Validation de l'appel (à lire en premier)** | [03_validation_appel_offres.md](docs/dossier-analyse/01_analyse/03_validation_appel_offres.md) |
| Index du dossier d'analyse | [docs/dossier-analyse/README.md](docs/dossier-analyse/README.md) |
| Exigences et traçabilité | [02_exigences/](docs/dossier-analyse/02_exigences/) — matrice générée par `scripts/construire_matrice_tracabilite.py` |
| Architecture de la solution (modules cibles) | [01_architecture_solution.md](docs/dossier-analyse/03_architecture/01_architecture_solution.md) |
| **Référentiels dynamiques (aucune référence figée)** | [08_referentiels_dynamiques.md](docs/dossier-analyse/03_architecture/08_referentiels_dynamiques.md) |
| MCD, séquences, BPMN 2.0, C4 | [03_architecture/](docs/dossier-analyse/03_architecture/) |
| Feuille de route et carnet des stories | [roadmap](docs/dossier-analyse/04_roadmap/01_roadmap.md) · [docs/stories/README.md](docs/stories/README.md) |
| Architecture logicielle, où va chaque classe, normes | [docs/architecture/](docs/architecture/) · [docs/normes/](docs/normes/) |
| Décisions | [docs/adr/](docs/adr/README.md) |

Le dossier d'analyse (`docs/dossier-analyse/`) est la référence du besoin : on ne le modifie pas pour le faire concorder
avec le code. Seules exceptions : l'ajout de lignes à la matrice des opérations par rôle et la régénération de la matrice de
traçabilité.

## Structure du dépôt

| Dossier | Contenu |
|---|---|
| `backend/` | Java 25, Spring Boot 4.1, Maven ; monolithe modulaire `ca.vinaitsolution.vinafoodservice` |
| `frontend/` | React 19, TypeScript strict, Vite, TanStack Query, react-i18next, React Router ; PWA pour la tablette ([ADR 0102](docs/adr/0102-tablette-hors-ligne-pwa-file-de-synchronisation.md)) |
| `e2e/` | Playwright + axe-core ; données en JSON (`e2e/donnees/*.json`) validées par `e2e/src/donnees.ts` |
| `perf/`, `pentest/` | JMeter ; tests d'intrusion de la pile locale (à recaler sur les données alimentaires) |
| `docker/`, `docker-compose.yml` | PostgreSQL (rôle applicatif soumis à la RLS), Keycloak, annuaire de démonstration, bac à sable Entra |
| `infra/` | Terraform AWS ca-central-1 |
| `scripts/` | Conversion de l'appel (`convertir_documents_ao.py`), matrice de traçabilité, BPMN (Python) |

## Commandes

Ports locaux, **distincts de VinaMedic et de PCI** :
- poste : PostgreSQL **55446**, API **8121** (mesure) et **8122** (E2E), client **5191** ;
- pile conteneurisée : API **8123**, client **5196**, Keycloak **8125**, bac à sable Entra **8126**.

```bash
docker compose up -d postgres                                   # base locale
cd backend  && ./mvnw verify                                    # tout : Checkstyle + toutes les suites + portes JaCoCo
cd backend  && ./mvnw verify -Punitaires                        # une suite seule : unitaires | architecture | integration | bdd
cd backend  && ./mvnw verify -Pcouverture                       # fusion des traces des 4 suites + portes JaCoCo (ADR 0166)
scripts/tester.sh unitaires architecture integration bdd couverture   # suites une à une, chronométrées
cd backend  && ./mvnw verify -Dopenapi.regenerer=true           # régénère docs/api/openapi.json
cd backend  && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
cd frontend && npm run verifier                                 # ESLint (frontières) + tsc + tests + couverture + build
cd e2e      && npm ci && npx playwright install && npm test   # ou npm run test:ecrans | test:parcours | test:exigences
docker compose up -d --build                                    # application complète
python3 scripts/convertir_documents_ao.py                       # 00_sources/*.md
python3 scripts/construire_matrice_tracabilite.py               # matrice de traçabilité
python3 scripts/generer_bpmn.py                                 # 03_architecture/bpmn/*.bpmn
```

## Architecture — règles non négociables

1. **Un module = un contexte métier.**
   - Socle : `commun`, `locataire`, `identite`, `referentiel`, `organisation`, `configuration`, `audit`, `retention`,
     `portabilite`, `notification`, `incident`.
   - À bâtir : `catalogue`, `tarification`, `recette`, `cout`, `menu`, `prevision`, `inventaire`, `approvisionnement`,
     `production`, `finance`, `traiteur`, `pilotage`, `integration`, `synchronisation`.
2. **Une responsabilité = un paquet** (ADR 0002) : `domaine/{entite, valeur, evenement, exception, service, politique, fabrique,
   port}`, `application/{commande, requete, vue, port, …}`, `infrastructure/…`, `api/…` ; côté client
   `domaine/application/infrastructure/ui`.
3. **Dépendances vers l'intérieur** : le domaine n'importe ni Spring, ni Jackson, ni JDBC, ni Jakarta.
4. **CQRS** (ADR 0003) : une commande est un record traité par `…Gestionnaire.traiter` ; une requête lit une vue par un port
   `…Lecture`.
5. **Isolation des modules** : un module n'en lit un autre que par ses `application.port`, ses `application.vue` et ses
   `domaine.evenement`.
6. **Horloge, identifiants, aléatoire injectés.** Persistance des nouveaux modules en Spring Data JPA (ADR 0009) ; quantités en
   `BigDecimal` avec unité (ADR 0103).
7. **Sécurité en refus par défaut** : chaque route est déclarée dans `ReglesAcces<Module>` ; permissions codées, rôles du tenant,
   résolus côté serveur. La **portée d'organisation** (donneur d'ordre, prestataire, fournisseur) filtre chaque lecture
   (ADR 0101).
8. **Multi-tenant** (ADR 0004, 0011) :
   - le tenant vient du jeton, et il doit être inscrit et actif ;
   - clé primaire `(locataire_id, id)` et RLS **forcée** sur chaque table ;
   - un autre tenant rend 404.
9. **Aucune référence fonctionnelle figée** (ADR 0005) : sites, contingents, types de repas et de plats, familles d'aliments,
   accords, intervalles de coût, catégories et causes de pertes, types de traiteur, seuils, rôles sont des **données du tenant**.
   Le code ne contient que des **stratégies** sélectionnables (règles de composition des menus, prévision) et des invariants du
   domaine.
10. **Recommandations explicables** (ADR 0104) : toute recommandation publie ses facteurs.
11. **Journalisation** : SLF4J ; seul `TraitementErreursController` journalise côté API ; aucun renseignement personnel, jeton ni
    secret.
12. **Multilingue** : fr-CA de référence, en-CA ; parité vérifiée des deux côtés.
13. Ces règles sont **exécutables** (ArchUnit, ESLint `boundaries`). Ne jamais affaiblir une règle pour faire passer un build :
    écrire un ADR.

## Tests — portes bloquantes

Mêmes portes que le socle :
- couverture ≥ 96 % des lignes et ≥ 92 % des branches, agrégée **et par classe ou par fichier** ;
- 100 % sur le domaine ;
- MSI ≥ 80 % (≥ 90 % sur le domaine) ;
- Testcontainers PostgreSQL 17, jamais H2 ;
- suites de contrat par port.

Tout test suit **Arrange / Act / Assert**. Cadence :
- **pendant une série de stories** : essais ciblés ;
- **en fin de série** : les suites une à une (`scripts/tester.sh tout`, puis `test:ecrans` et les e2e de la série aux 4 largeurs) ;
- **la nuit ou en fin de semaine** : suite e2e complète, mutation, JMeter.

## Interface — exigences permanentes

- WCAG 2.2 AA / SGQRI 008 3.0 : axe-core à 0 dans chaque état.
- 390 / 768 / 1280 / 1680 px, sans défilement horizontal ni superposition.
- **Cibles ≥ 44 px** (tablette en cuisine).
- Aucun libellé en dur ; modales `<dialog>`.
- Listes paginées (sauf hors ligne) ; clés de cache préfixées du tenant.
- Tout nouvel écran ajoute ses opérations dans la [matrice des opérations par rôle](docs/dossier-analyse/02_exigences/06_matrice_operations_par_role.md)
  et son entrée dans `e2e/donnees/ecrans.json`.

## Définition de « terminé »

- Exigences `EF` / `ENF` servies et nommées dans la story ; matrice de traçabilité régénérée.
- Conception écrite avant le code : séquence, MCD, contrat, grille OWASP.
- Tests AAA ; portes vertes ; ArchUnit et ESLint à 0.
- À jour : OpenAPI, SLO, matrice d'accès du pentest, plan JMeter.
- ADR si la décision est structurante (à partir de 0105).
- Revue par le sous-agent `gardien-architecture`.
