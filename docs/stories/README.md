# Carnet des stories — VinaFoodService

Une story = une branche `feature/VF-xx-…` vers `develop`, une fiche `VF-xx.md` écrite **avant** le code : critères
d'acceptation, conception (séquence, MCD, contrat, grille OWASP), essais. Ordre et lots : [feuille de route](../dossier-analyse/04_roadmap/01_roadmap.md) ; ordre de traitement : [planning](planning.md).
Exigences : [fonctionnelles](../dossier-analyse/02_exigences/01_exigences_fonctionnelles.md),
[non fonctionnelles](../dossier-analyse/02_exigences/02_exigences_non_fonctionnelles.md).

| Story | Titre | Exigences | Modules | Dépend de | Lot | État |
|---|---|---|---|---|---|---|
| VF-00a | Socle repris de VinaMedic : renommage, modules de santé retirés, portes vertes ; OpenAPI, journaux, CI/CD DevSecOps, SBOM, portabilité, accessibilité | ENF-03, 05, 18, 20, 24-29, 31-35 | socle | — | 0 | Stabilisé (portes JaCoCo par classe traitées ; verify en fin de série) |
| [VF-00b](VF-00b.md) | Gabarit de tenant alimentaire : types de référentiels et valeurs initiales (contexte `demo`), tenant de démonstration | ENF-35, EF-61 | `referentiel` | VF-00a | 0 | Fait |
| [VF-01a](VF-01a.md) | Régions, sites (fuseau, capacité, type), lieux de stockage typés ; deux catalogues désignés | EF-61, ENF-35, ENF-11 | `organisation` | VF-00b | A | Fait |
| [VF-01b](VF-01b.md) | Organisations partenaires (prestataires, fournisseurs), affectations datées aux sites | EF-52, ENF-24, ENF-35 | `organisation` | VF-01a | A | Fait |
| [VF-01d](VF-01d.md) | Modification d'un site (nom, région, fuseau, capacité) sous verrou optimiste (ADR 0040) ; la fermeture termine les affectations | EF-61, ENF-05 | `organisation` | VF-01a | A | Fait |
| [VF-01c](VF-01c.md) | **Portée d'organisation** : chaque lecture filtrée par les sites de l'organisation de l'utilisateur (ADR 0101) | EF-52, ENF-11, ENF-24 | `organisation`, `identite` | VF-01b | A | Fait |
| [VF-02](VF-02.md) | Catalogue des denrées : catégories, unités et conversions, valeurs nutritionnelles, allergènes ; articles des fournisseurs | EF-29, EF-30 | `catalogue` | VF-01a | A | Fait |
| [VF-03](VF-03.md) | Prix par fournisseur et par période (ajout seul), contrats d'approvisionnement, chargement des listes de prix (fichier) et quarantaine | EF-09, EF-43 (prix convenus) | `tarification`, `integration` | VF-02 | A | Fait |
| [VF-03b](VF-03b.md) | Portée de la tarification : chef de site (prix de ses sites), fournisseur (ses listes, chargement) | EF-09, EF-52, ENF-11, ENF-24 | `tarification`, `identite` (port de l'organisation de l'utilisateur) | VF-26, VF-03 | A | Fait |
| [VF-03c](VF-03c.md) | Chargements simultanés d'un même fournisseur : prix en vigueur lu et liste ajoutée dans une même transaction, sous verrou consultatif (tenant, fournisseur) | EF-09, ENF-05 | `tarification` | VF-03 | A | Fait |
| [VF-04](VF-04.md) | Bottin de recettes : mets unique, versions immuables (brouillon, active, remplacée), ingrédients, étapes, cuisson, maintien de la qualité, allergènes calculés, portions, rendement, mise à l'échelle, ustensiles | EF-01, 03-06 | `recette` | VF-02 | A | Fait |
| [VF-04b](VF-04b.md) | Photographies de recette : port de stockage (local, objet), type validé par octets magiques, taille bornée, réencodage sans EXIF, affichage par `fetch` authentifié ; impression de la fiche | EF-07 | `recette` | VF-04 | A | Fait |
| [VF-05](VF-05.md) | Gabarits : au plus 10 substituts par composante (même catégorie, quantité propre), variante lue sans être enregistrée, allergènes recalculés | EF-02 | `recette`, `catalogue` | VF-04 | A | Fait |
| [VF-05b](VF-05b.md) | Valeurs nutritives de la recette et de la variante : unité de masse désignée par le tenant, somme des ingrédients, arrondis d'étiquetage | EF-02, EF-30 | `recette`, `catalogue` | VF-05 | A | Fait |
| [VF-06](VF-06.md) | Coût de revient : recette, portion, selon fournisseur et site ; intervalles de coût ; ingrédients sans prix signalés | EF-08, 10, 12 | `cout` | VF-03, VF-04 | A | Fait |
| [VF-07](VF-07.md) | Contingents, cédules (jours présents et absents) ; cycle de menus par site calé sur les cédules ; journées d'exception | EF-17, 19 | `prevision`, `menu` | VF-01a | A | Fait |
| [VF-08](VF-08.md) | Menus d'un cycle ; règles de composition par stratégie (non-redondance, harmonie, équilibre de coût, répétition, couverture des types) ; validation par la gestion de contrats ; coût prévisionnel du menu et du cycle | EF-11, 18, 20-22, 27 | `menu`, `cout` | VF-06, VF-07 | A | Fait |
| [VF-09](VF-09.md) | Commandes : besoins calculés (menus × présences prévues − inventaire − en attente), validation, bon de commande PDF envoyé (boîte d'envoi) | EF-36, 37 | `approvisionnement`, `notification` | VF-08 | A | Fait |
| [VF-10](VF-10.md) | Réception : qualité, conformité au bon, substitutions, retours, attestation, demande de remboursement ; mise en inventaire par événement ; intégration production → inventaire | EF-39-42, EF-33 | `approvisionnement`, `inventaire`, `notification` | VF-09 | A | Fait (reste à faire : lots et lieux à la réception VF-12, hors ligne VF-15, e2e et tirs JMeter à jouer) |
| [VF-11](VF-11.md) | Inventaire : mouvements (ajout seul), inventaire théorique, prises d'inventaire périodiques, écarts et ajustements motivés, valeur par site | EF-31-33, 35 | `inventaire` | VF-10 | B | Fait |
| [VF-12](VF-12.md) | Lots et péremption ; registre de congélation | EF-34, 44 | `inventaire` | VF-11 | B | Fait |
| [VF-13](VF-13.md) | Production planifiée, produite, servie ; surplus et réemploi ; pertes, catégories et causes | EF-45, 46, 50 | `production` | VF-11 | B | Fait |
| [VF-14](VF-14.md) | Alertes métier configurables : utiliser en priorité, date limite, surplus, inventaire critique, écarts | EF-47 | `pilotage`, `notification` | VF-12, VF-13 | B | Fait (reste à faire : notification par abonnement, e2e et tirs JMeter à jouer) |
| [VF-15](VF-15.md) | Tablette hors ligne (PWA) : téléchargement par site, file locale chiffrée, synchronisation idempotente, conflits ; réception, inventaire, registres | EF-38, 58, ENF-15 | `synchronisation`, client | VF-10, VF-13 | B | Fait (reste à faire : registres de production et de congélation, lieux de stockage et lots hors ligne ; purge du journal des clés ; e2e, BDD 48 et tir JMeter à jouer) |
| [VF-16](VF-16.md) | Présences prévues et réelles ; facteurs (travaux, événements ; météo reportée au module `integration`) ; prévision de fréquentation par stratégie | EF-55 | `prevision` | VF-07 | C | Fait |
| [VF-17](VF-17.md) | Popularité relative des plats (autres choix, contingent, saison, site) ; menus composés selon la popularité | EF-23, 24 | `prevision`, `menu` | VF-13, VF-16 | C | Fait |
| [VF-18](VF-18.md) | Quantités recommandées par mets, avec leurs facteurs explicatifs | EF-25, 64 | `prevision` | VF-17 | C | Fait |
| [VF-19](VF-19.md) | Recommandation de menus (période, événements, site) ; réemploi des surplus proposé ; optimisation des ingrédients communs | EF-26, 48, 49 | `menu` | VF-17, VF-13 | C | Fait |
| [VF-20](VF-20.md) | Simulation de scénarios de menus et de production | EF-28 | `menu`, `cout`, `prevision` | VF-19 | C | Fait |
| [VF-21](VF-21.md) | Contrôle hebdomadaire des prix facturés contre les prix convenus ; demandes de crédit et de charge | EF-43 | `finance`, `tarification` | VF-10 | D | Fait |
| [VF-22](VF-22.md) | Budgets par site et prestataire ; engagements, comptes à payer, débours ; vue du prestataire (budget, prévisionnel hebdomadaire) | EF-51-53 | `finance` | VF-21 | D | Fait |
| [VF-23](VF-23.md) | Transactions intersites : transferts, production centralisée, charges internes | EF-54 | `finance`, `inventaire` | VF-11 | D | Fait |
| [VF-24](VF-24.md) | Rapports de coûts : périodes, consolidation, comparaison entre sites et périodes, évolution et attribution des variations ; exports | EF-13-16 | `pilotage`, `cout` | VF-06, VF-13 | D | Fait |
| [VF-25](VF-25.md) | Tableaux de bord par profil (terrain, gestionnaire, direction, organisation) : indicateurs retenus par le tenant et permis site par site, période publiée, indicateur indisponible annoncé | EF-60 | `pilotage`, `configuration` | VF-24 | D | Fait |
| [VF-26](VF-26.md) | Fédération Entra ID / External ID par tenant ; SCIM 2.0 ; groupes → rôles ; MFA de l'administration | ENF-08-10 | `identite` | VF-01b | E | Fait |
| [VF-27](VF-27.md) | Connecteur SAP BTP : budgets, engagements, factures, demandes de crédit | EF-56, ENF-04 | `integration`, `finance` | VF-22 | E | Fait |
| [VF-28](VF-28.md) | Échanges fournisseurs : listes de prix par API, bons par API, avis de livraison | EF-09, 37, 41 | `integration` | VF-03, VF-09 | E | Fait |
| [VF-29](VF-29.md) | Reprise des données : gabarits, validation, lots rejouables, rapport d'erreurs | EF-59 | `integration` | VF-04, VF-11 | E | Fait |
| [VF-30](VF-30.md) | Service de traiteur : demande du résident, examen, production, sortie d'inventaire | EF-57 | `traiteur` | VF-13 | E | Fait |
| [VF-31](VF-31.md) | Contrôles de cohérence et détection d'anomalies (corrections répétées, écarts hors norme) ; journal d'audit des saisies | EF-62, 63 | `pilotage`, `audit` | VF-11, VF-13 | E | Fait |
| [VF-32](VF-32.md) | Métriques de licence historisées (sites et utilisateurs actifs) | ENF-16 | `locataire` | VF-01a | E | Fait |
| [VF-33](VF-33.md) | Relève inter-régions et exercice documenté ; supervision, alertes d'exploitation, procédure des sévérités S1-S4 et billetterie | ENF-13, 14, 17, 19, EC-16 | `infra` | VF-00a | F | Fait |
| [VF-34](VF-34.md) | Tir de charge : 50 utilisateurs simultanés, budgets SLO | ENF-12 | `perf` | lot D | F | Fait |
| [VF-34b](VF-34b.md) | Correctif de performance : lectures composées du pilotage (alertes, tableau de bord, anomalies, rapport de coûts) sous leur budget — lecture multi-sites par source, transaction unique, références mémoïsées | ENF-12 | `pilotage` et ports des modules sources | VF-34 | F | Fait |
| [VF-35](VF-35.md) | Test d'intrusion de toutes les routes, par population (donneur, prestataire, fournisseur) | ENF-24, 28 | `pentest` | lot E | F | Fait (rapport et matrice de couverture hors dépôt ; [ADR 0164](../adr/0164-retrait-du-recepteur-mllp-herite-reduction-de-la-surface-d-attaque.md)) |
| [VF-36](VF-36.md) | Dossier de proposition technique : architecture et lieux des données, composantes tierces, dictionnaire de données, feuille de route sur 5 ans, documentation FR, gouvernance de sécurité, SOC 2 Type 1, questionnaire de cybersécurité | ENF-01, 02, 06, 07, 21-23, 30, ES-11 | docs | lot E | F | Fait (partie confidentielle hors dépôt ; écarts d'infrastructure dans la fiche) |
| VF-37 | E2E par exigence fonctionnelle : un jeu JSON par EF (EF-01 à EF-64), exécuteur générique, porte de complétude, rapport par exigence ; 167 tests, 8 écarts déclarés et repris par les stories d'origine | EF-01 à EF-64 | `e2e`, CI | toutes | F | Fait |
| VF-38 | Suites de tests lancées séparément (unitaires, architecture, intégration, BDD, couverture fusionnée, e2e écrans et parcours), un job de CI par suite ; BDD accéléré (connexions de test en pool) ; 7 échecs de la passe complète corrigés | ENF-28 | `backend`, `frontend`, `e2e`, CI | toutes | F | Fait |
| [VF-39](VF-39.md) | Exclusion effective des données exclues des calculs (prévision, popularité, quantités, rapport des portions servies) ; contrôles de cohérence servi > produit, perte > stock, réception > commandé, prix reçu hors intervalle, modification après clôture ; onglet des seuils des anomalies ; destruction et portabilité vérifiées | EF-63, EF-62, ENF-12 | `pilotage`, `commun`, `production`, `inventaire`, `approvisionnement`, `prevision`, client | VF-31, VF-34b | F | Fait |
| [VF-40](VF-40.md) | Tablette hors ligne, suites de VF-15 : registres de production (portions, surplus) et de congélation (mise au congélateur, sortie), lots reçus et lieux de stockage dans les données du site ; écran de la durée hors ligne (`If-Match`) ; purge planifiée du journal des clés | EF-38, 58, ENF-15 | `synchronisation`, `production`, `inventaire`, client | VF-15 | F | Fait ([ADR 0168](../adr/0168-registres-hors-ligne-version-lue-par-instant-duree-parametrable-purge-des-cles.md)) |
| [VF-43](VF-43.md) | Avis au résident par courriel consenti, par demande de traiteur (hypothèse Q-30) | EF-57, ENF-12 | `traiteur`, `notification`, client | VF-30 | F | À faire ([ADR 0171](../adr/0171-avis-au-resident-courriel-consenti-par-demande.md)) |
| [VF-44](VF-44.md) | Devise de tenue et taux de change datés ; conversion des factures étrangères (hypothèse Q-33) | EF-43, 51, 52 | `finance`, client | VF-22, VF-41 | F | À faire ([ADR 0172](../adr/0172-devise-de-tenue-et-taux-de-change-dates.md)) |
| [VF-45](VF-45.md) | Changement de prestataire en cours d'exercice : budgets bornés à la période de service, attribution par date (hypothèse Q-34) | EF-51-53, ENF-24 | `finance`, `pilotage`, client | VF-44 | F | À faire ([ADR 0173](../adr/0173-budget-par-prestataire-borne-a-sa-periode-de-service.md)) |
| [VF-46](VF-46.md) | Réponse du fournisseur aux demandes de crédit et de charge par le portail (hypothèse Q-31) | EF-43, ENF-24 | `finance`, `notification`, client | VF-41 | F | À faire ([ADR 0174](../adr/0174-reponse-du-fournisseur-par-le-portail.md)) |
| [VF-47](VF-47.md) | Profil OData paramétrable du connecteur comptable (hypothèse Q-06) | EF-56, ENF-04 | `integration`, client | VF-41 | F | À faire ([ADR 0175](../adr/0175-profil-odata-parametrable-du-connecteur-comptable.md)) |

## Reste à faire

État au 19 décembre 2026 : 50 stories faites (dont VF-00a, stabilisée, et le correctif VF-34b). Les portes lentes (`mvn verify`, `npm run verifier`,
e2e aux 4 largeurs) se jouent une fois en fin de série. Les questions Q-06, Q-30, Q-31, Q-33 et Q-34 ne bloquent plus : VF-43 à VF-47
les livrent sur des [hypothèses de travail](../architecture/hypotheses-de-travail-questions-ouvertes.md).

| Prête quand | Stories |
|---|---|
| Prêtes (VF-34b faite) | Suites de VF-34b : présences prévues du tableau de bord et coûts du rapport lus pour tous les sites en une fois ; calcul asynchrone matérialisé des alertes et anomalies si le tir de recette à 200 sites l'exige (ADR 0163) ; tir de recette complet `vf34-charge` (50 puis 100 utilisateurs, 720 s) |
| Prêtes | suites de VF-28 : pré-remplissage de la saisie de réception par l'avis de livraison (lecture publiée), épinglage de l'adresse résolue, gestionnaire de secrets interrogé à chaud ; suites de VF-31 : export des anomalies (Q-39), rétention du journal des saisies (Q-38) ; suites de VF-39 : prix facturé comparé au prix convenu, définition de la clôture de période à confirmer ; suites de VF-24 : coût par convive, achats, valeur d'inventaire ; suites de VF-25 : composition par profil, budget ; suites de VF-14 : notification des alertes par abonnement, alertes dans la destruction et la portabilité du tenant |
| Prêtes (VF-21 fusionnée) | Suites de VF-21 : unicité en base d'une demande en cours par ligne, pièce jointe et export CSV du contrôle |
| Prêtes (VF-20 faite) | Suites de VF-20 : répartition par popularité observée (port des quantités de VF-18), variation des présences par contingent à l'écran |
| Prête (VF-23 fusionnée) | Suite de VF-29 : cible « inventaire d'ouverture » (`TypeOrigine.REPRISE`) ; suites de VF-23 : lots dans les transferts, retour d'un transfert en transit |
| Prêtes (VF-22 fusionnée) | Suites de VF-22 : source « budget » des alertes de VF-14, contrepassation de l'ajustement d'une demande refusée, reprise des imputations en échec (outbox) (changement de prestataire et devise : VF-45, VF-44) |
| Prêtes (VF-27 faite) | Suites de VF-27 : hypothèses SAP BTP H1 à H6 rendues paramétrables par VF-47 ; rechargement d'une ligne en quarantaine sans modification côté comptable (chargement complet sans `depuis`) ; existence de la denrée d'une correspondance `ARTICLE` ; imputations budgétaires en échec de VF-22 passées par la boîte d'envoi ; serveur comptable simulé pour les tirs JMeter de fin de semaine |
| Lots D et E | Suites de VF-35 : portée du prestataire sur la liste des organisations partenaires (à arbitrer), libellés HL7 hérités du client (vitrine, aides, modules du tenant, messages) à retirer ; suites de VF-36 : expiration du seau des journaux d'accès, signature des images, balayage planifié, mise à jour automatisée des dépendances, révision de `02-architecture-logicielle.md` |
| VF-30 fusionnée | Suites de VF-30 (avis au résident : VF-43) : facturation des services de traiteur (`finance`), menu du jour de l'espace résident |

