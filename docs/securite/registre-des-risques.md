# Registre des risques de sécurité — VinaFoodService

Exigence : ENF-23 (gestion des risques). Méthode : [politique de sécurité § 4](politique-de-securite.md#4-gestion-des-risques)
(ISO/IEC 27005). Contrôles cités : [cadre de contrôles](cadre-de-controles.md). Revue : chaque trimestre par le comité de
sécurité, et après tout incident S1 ou S2, toute décision d'architecture structurante et tout nouveau tiers.

## Échelle

- **Vraisemblance (V)** : 1 rare · 2 possible · 3 probable · 4 quasi certain.
- **Impact (I)** : 1 mineur · 2 modéré (un site, quelques heures) · 3 majeur (un tenant, données exposées ou service arrêté une
  journée) · 4 critique (plusieurs tenants, ou renseignements personnels exposés).
- **Niveau = V × I** : 1-3 faible · 4-6 moyen · 8-9 élevé · 12-16 critique. Un risque résiduel élevé ou critique est accepté par
  écrit par la direction, ou traité.

Les cotes **résiduelles** supposent les contrôles « En place » ; un contrôle « Partiel » ou « À mettre en place » est cité dans le
traitement, et le risque est réévalué à sa mise en place.

## Registre

| # | Risque | Actif | V × I initial | Contrôles | V × I résiduel | Traitement prévu | Responsable (rôle) |
|---|---|---|---|---|---|---|---|
| R-01 | Fuite de données entre tenants par un défaut de requête | Base partagée | 3 × 4 = 12 | INF-01, INF-02, CHG-02 | 1 × 4 = 4 | Essais d'intrusion par population (VF-35) | Architecte |
| R-02 | Fuite entre organisations d'un même tenant (un prestataire voit un autre site ; un fournisseur voit le prix d'un concurrent) | Portée d'organisation | 3 × 3 = 9 | IAM-02, CHG-04 | 1 × 3 = 3 | Essais d'intrusion par population (VF-35) | Architecte |
| R-03 | Compte d'administration du tenant compromis | Identités | 3 × 3 = 9 | IAM-03, IAM-05, IAM-04 | 2 × 3 = 6 | Revue des accès (IAM-08) | RSI |
| R-04 | Accès abusif ou erroné d'un membre du personnel de l'éditeur aux données d'un client | Production | 2 × 4 = 8 | IAM-07, GOV-04, INF-06 | 1 × 4 = 4 | Accès temporaires journalisés ; CloudTrail (IAM-07) | Responsable de l'exploitation |
| R-05 | Compromission du compte AWS ou rançongiciel | Infrastructure, sauvegardes | 2 × 4 = 8 | CON-02 (coffre verrouillé), IAM-07 | 2 × 4 = 8 | Passer le coffre de sauvegarde en mode « conformité » ; compte de sauvegarde distinct | Responsable de l'exploitation |
| R-06 | Perte de la région principale | Disponibilité | 1 × 4 = 4 | CON-03, CON-04 | 1 × 3 = 3 | Exercice annuel de relève | Responsable de l'exploitation |
| R-07 | Corruption logique ou suppression erronée | Intégrité | 2 × 3 = 6 | CON-01, CHG-06, INF-06 | 1 × 3 = 3 | Essai trimestriel de restauration (CON-05) | Responsable de l'exploitation |
| R-08 | Vulnérabilité d'une bibliothèque ou d'une image exploitée | Application | 3 × 3 = 9 | VUL-01, CHG-03 | 2 × 3 = 6 | Balayage hebdomadaire des images en service (VUL-02), délais de correctif (VUL-03) | Architecte |
| R-09 | Secret divulgué dans le dépôt ou un journal | Secrets | 2 × 4 = 8 | CHG-03 (gitleaks), PRO-07 | 1 × 4 = 4 | Rotation des secrets à chaque départ | RSI |
| R-10 | Falsification de saisies pour fausser les analyses (pertes, inventaire, réceptions) | Intégrité métier | 3 × 2 = 6 | INF-07, CHG-06 | 2 × 2 = 4 | Compléter les détecteurs d'anomalies (suites de VF-31) | Architecte |
| R-11 | Tablette perdue ou volée en cuisine | Données du site | 3 × 2 = 6 | INF-10 | 2 × 1 = 2 | Gestion de flotte du client (responsabilité partagée) | Client et RSI |
| R-12 | Connecteur détourné vers une destination non prévue (SSRF) ou secret d'un connecteur exposé | Intégrations | 2 × 3 = 6 | Hôtes autorisés, aucune redirection, secrets au coffre ([ADR 0157](../adr/0157-connecteurs-fournisseurs-strategies-secrets-au-coffre-ssrf-et-envoi-differe.md)), adresse résolue épinglée, sans réassociation DNS ([ADR 0181](../adr/0181-epinglage-de-l-adresse-resolue-des-appels-sortants.md), VF-53) | 1 × 3 = 3 | Gestionnaire de secrets interrogé à chaud (suite de VF-28) | Architecte |
| R-13 | Données hors du Québec sans autorisation (relève en Alberta, tiers hors Canada) | Lieu des données | 3 × 3 = 9 | PRO-03 | 2 × 3 = 6 | Autorisation écrite du client ou variante de relève au Québec ([lieux des données § 7](../exploitation/lieux-des-donnees.md#7-points-ouverts)) | RSI |
| R-14 | Liquibase 5 sous licence FSL : usage contesté | Chaîne de construction | 1 × 2 = 2 | GOV-05 | 1 × 2 = 2 | Avis juridique ; repli Liquibase 4 ou Flyway ([composantes tierces § 6](../architecture/composantes-tierces.md#6-gestion-des-composantes-tierces-enf-06)) | Direction |
| R-15 | Incident non détecté faute de centralisation des événements de sécurité | Détection | 3 × 3 = 9 | INF-08, INF-09 (partiel) | 3 × 3 = 9 | Activer GuardDuty et la centralisation (SIEM) ; **élevé jusqu'à la mise en place** | Responsable de l'exploitation |
| R-16 | Absence d'historique d'audit (produit neuf) : assurance insuffisante pour le client | Confiance | 4 × 2 = 8 | ASS-01, ASS-02 | 4 × 2 = 8 | [Plan SOC 2](plan-soc2.md) ; rapports de l'hébergeur ; **élevé jusqu'au rapport Type 1** | Direction |
| R-17 | Résidus du socle repris (messages hérités) qui élargissent la surface d'attaque | Infrastructure | 2 × 2 = 4 | INF-03 ; récepteur MLLP retiré ([ADR 0164](../adr/0164-retrait-du-recepteur-mllp-herite-reduction-de-la-surface-d-attaque.md)) ; règle ArchUnit : aucun socket hors de l'annuaire | 1 × 1 = 1 | Retirer les messages hérités (VF-36) | Responsable de l'exploitation |
| R-18 | Départ d'une personne clé (petite équipe) | Continuité de l'éditeur | 3 × 3 = 9 | Documentation versionnée, ADR, infrastructure par le code | 2 × 3 = 6 | Suppléant désigné pour chaque rôle de sécurité ; dépôt fiduciaire du code proposé au client | Direction |

## Risques résiduels élevés acceptés

| # | Motif | Échéance |
|---|---|---|
| R-05 | Coffre en mode gouvernance : un administrateur muni du droit de lever le verrou peut supprimer des sauvegardes | Avant la mise en production |
| R-15 | Détection centralisée non encore active | Avant la mise en production |
| R-16 | Produit sans rapport d'audit indépendant | Rapport SOC 2 Type 1 (plan SOC 2) |

Ces trois acceptations sont à signer par la direction ; elles sont communiquées au client avec leur plan d'action.
