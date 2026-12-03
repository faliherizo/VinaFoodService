# Reprise de session — VinaFoodService

Point d'entrée d'une session Claude Code ouverte sur `~/project/VinaFoodService`.

## Le produit

SaaS multi-tenant de gestion des services alimentaires. Premier appel visé : **AM011681** (Hydro-Québec). Tout part du
[dossier d'analyse](AM011681_Dossier_Analyse/README.md) ; lire d'abord
[la validation de l'appel](AM011681_Dossier_Analyse/01_analyse/03_validation_appel_offres.md). Les exigences minimales 4 et 5
sont éliminatoires pour un produit neuf. La direction tranche : partenariat ou premier client en production avant le dépôt.

## État au 3 décembre 2026

| Bloc | État |
|---|---|
| Appel d'offres → Markdown | Fait : 14 documents dans `00_sources/`, `scripts/convertir_documents_ao.py` |
| Analyse, exigences | Faites : synthèse, acteurs, validation ; EF-01 à 64, ENF-01 à 35, ES, EC ; matrice de traçabilité générée (aucune exigence sans story) ; opérations par rôle ; 14 questions au client |
| Architecture | Faite : solution et modules, C4 C1-C3, MCD, séquences, 7 BPMN 2.0 générés, déploiement, CI/CD, référentiels dynamiques, intégrations, sécurité ; ADR 0100 à 0104 |
| Roadmap, stories | Faites : lots 0 à F ; carnet VF-00a à VF-36 |
| Socle de code (VF-00a) | **En cours**. Socle VinaMedic copié et renommé, modules de santé retirés. Serveur : compile, essais compilés, **non exécutés** (Docker figé, disque plein). Client : `npm run verifier` **vert** (663 essais, 100 % des lignes). E2E : compile et passe le lint, **non joué** |

## Prochaines étapes, dans l'ordre

1. **Libérer de l'espace disque** (le disque était à 100 %) et rétablir Docker. Il occupe 28 Gio ; Docker Desktop ne répondait
   plus.
2. Jouer `cd backend && ./mvnw verify -Dopenapi.regenerer=true`, puis corriger un à un. On attend des essais d'intégration et
   des scénarios BDD qui citent encore des données de santé, notamment :
   - `backend/src/bdd/resources/donnees/*.json` ;
   - `EtapesConfiguration` et `ContexteBdd` ;
   - les scénarios 00 et 08.
3. Dettes héritées ([ADR 0100](adr/0100-socle-repris-de-vinamedic.md)) :
   - `referentiel` garde les « types d'identifiant » de patient ;
   - la notification `MESSAGE_EN_EXCEPTION` n'a plus d'émetteur ;
   - textes i18n et messages serveur des écrans retirés ;
   - `pentest/` (9 suites utilisent des patients comme données témoins) et `perf/outils/generer-plans` à recaler ;
   - specs e2e retirées (notifications MT-08, sécurité ST-12 a) à réécrire avec des déclencheurs alimentaires ;
   - indicateurs du tableau de bord à définir (lot D) ;
   - exemples de santé à remplacer dans `docs/architecture/` (guide DDD, architecture logicielle), `docs/performance/sli-slo-sla.md`
     (routes retirées) et `docs/securite/` (rapports d'intrusion de VinaMedic).
4. `git init`, premier commit, dépôt distant, CI ; indexation GitNexus.
5. **VF-00b** : gabarit de tenant alimentaire (référentiels du §2 de `08_referentiels_dynamiques.md`), tenant de démonstration.
6. Puis le lot A, story par story : VF-01 à VF-10.

## Pile locale

Ports : PostgreSQL 55446, API 8121 (mesure) et 8122 (E2E), client 5191 ; pile conteneurisée : API 8123, client 5196, Keycloak
8125, bac à sable Entra 8126. Ils sont distincts de VinaMedic (55436, 8103, 5186…) et de PCI.
