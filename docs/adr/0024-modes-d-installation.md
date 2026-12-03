# ADR 0024 — Deux modes d'installation : plateforme SaaS au Québec, ou installation dédiée dans l'infrastructure de l'organisme

- **Statut :** Accepté · **Date :** 2026-11-19

## Contexte
Un établissement de santé peut exiger que la solution soit hébergée **dans son infrastructure interne**, ou préférer un modèle
**SaaS** infonuagique, avec des données au Canada et de préférence au Québec (DV-4.21). La plateforme est
conçue multi-tenant (ADR 0004) et livrée en conteneurs (ADR 0010).

## Options
1. SaaS seulement : écarte l'hébergement interne.
2. Base de code distincte pour l'installation interne : double maintenance, écarts de sécurité.
3. **Un seul logiciel, deux modes d'exploitation** : plateforme SaaS multi-tenant hébergée au Québec, ou installation dédiée chez
   l'organisme avec **un tenant** (plus le tenant de formation), mêmes images, mêmes règles (RLS forcée, portée plateforme réservée à
   l'éditeur ou à l'exploitant désigné).

## Décision proposée
Option 3. Le mode est une donnée d'exploitation (variables d'environnement, profils), jamais une condition dans le code métier. En
installation dédiée : console de la plateforme réservée à l'exploitant désigné par l'organisme, préfacturation inactive
(module désactivé), connecteurs configurés par l'équipe d'intégration de l'organisme.

## Conséquences
- (+) Couvre les deux attentes sans fourche du code ; le tenant de formation existe dans les deux modes.
- (−) L'exploitation de l'installation interne (sauvegardes, correctifs, supervision) doit être répartie par contrat.
- (−) Les tests de performance doivent couvrir les deux dimensionnements.

## Reprise dans VinaFoodService (27 novembre 2026)
L'appel d'offres SQCN-SRI-2026-5126-01 exige la conformité infonuagique ministérielle (DV-4.2), l'accès du fournisseur par la VGTI
de l'établissement (DV-4.12) et l'hébergement au Canada (DV-4.21), sans trancher entre nuage qualifié et centre de données de
l'établissement : c'est la décision ouverte D-03, liée à [Q-07](../SQCN-SRI-2026-5126-01_Dossier_Analyse/06_questions_client/01_questions_ouvertes.md). Les deux modes restent ouverts jusqu'à la réponse.
