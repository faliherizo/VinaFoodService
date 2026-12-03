# ADR 0100 — Socle repris de VinaMedic, modules de santé exclus

- **Statut :** Accepté · **Date :** 2026-12-03 · **Story :** VF-00a · **Exigences :** ENF-24, ENF-34, ENF-35

## Contexte
VinaFoodService répond à l'appel AM011681 (Hydro-Québec, services alimentaires) et vise d'autres donneurs d'ordre. VinaMedic
dispose d'un socle éprouvé :
- monolithe modulaire, DDD / Clean / CQRS ;
- multi-tenant avec RLS forcée ;
- identité (OIDC, compte local, LDAPS, MFA) ;
- référentiels, configuration, audit, rétention, portabilité, notifications, incidents ;
- CI/CD DevSecOps, Terraform AWS, portes de qualité.

## Options
1. Repartir de zéro.
2. Partager une bibliothèque commune entre les deux produits.
3. **Copier le socle** (fichiers versionnés de `develop`) et le renommer, sans les modules de santé.

## Décision
**Option 3.**
- Paquet `ca.vinaitsolution.vinafoodservice` ; préfixes `VINAFOOD_` et `vinafood`.
- Ports locaux distincts de VinaMedic et de PCI : PostgreSQL 55446, API 8121 (mesure) et 8122 (e2e), client 5191, pile 8123 et 5196,
  Keycloak 8125, bac à sable Entra 8126.
- Modules retirés : `patient`, `parcours`, `laboratoire`, `pharmacie`, `microbiologie`, `consommation`, `decision`, `suivi`,
  `intervention`, `rapport`, `integration` (HL7/MLLP), ainsi que leurs écrans, essais, scénarios BDD, specs e2e, plans JMeter et
  ADR.
- L'export de portabilité perd sa branche « identifiants patient en clair ».
- Les écouteurs d'audit et de notification branchés sur des événements de santé sont retirés.
- Les ADR du socle gardent **leur numéro d'origine**, pour la traçabilité ; les décisions propres à VinaFoodService commencent à **0100**.

## Conséquences
- (+) Démarrage immédiat, avec les portes de qualité et la sécurité déjà éprouvées.
- (−) Deux bases de code divergent : un correctif de sécurité du socle se reporte à la main dans les deux.
- (−) Dettes héritées, consignées dans la fiche de reprise :
  - le module `referentiel` garde les « types d'identifiant » (conçus pour les dossiers patients) ;
  - la notification `MESSAGE_EN_EXCEPTION` est sans émetteur ;
  - la suite d'intrusion et les plans JMeter sont à recaler sur les données alimentaires ;
  - les textes i18n des écrans retirés sont encore présents.
