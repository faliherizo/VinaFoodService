# ADR 0110 — Relève inter-régions en veille réduite, bascule décidée par une personne, racine Terraform de bascule autonome

- **Statut :** Accepté · **Date :** 2026-12-03 · **Story :** VF-33 · **Exigences :** ENF-14 (sauvegarde, restauration, relève sur
  site externe, aucune perte, plan testé et audité chaque année), EC-16 (CI §7), ENF-13 (disponibilité 99,9 %), ENF-02 (lieux
  des données) · **Complète :** ADR 0024 (modes d'installation)

## Contexte

L'appel exige un **site de relève externe** (CI §7) qui couvre les serveurs, les équipements, les télécommunications et les
copies de sécurité. Il exige aussi **aucune perte ni corruption de données**, un test annuel par simulation d'une situation réelle
et un audit indépendant annuel. Il ne chiffre ni RPO ni RTO : le niveau de service en mode désastre est défini par le client
(CI §7) et renvoie à une « annexe F » absente des documents publiés.

L'architecture (06_deploiement.md §5) propose :
- **RPO ≤ 5 min** et **RTO ≤ 4 h** pour un sinistre régional ;
- production en `ca-central-1` (Montréal), relève en `ca-west-1` (Calgary) ;
- aucune donnée hors du Canada.

La question Q-05 demande au client si la relève à Calgary est acceptable (CI §14.1 : pas de renseignements personnels hors
Québec sans autorisation écrite).

Le socle Terraform hérité est une racine unique, mono-région. Ses sauvegardes restent dans la région principale : un sinistre
régional les emporterait avec la production.

## Options

### Région de relève
1. **Seconde zone de `ca-central-1`** : le Multi-AZ la couvre déjà. Elle ne survit pas à un sinistre régional, donc elle n'est
   pas un site externe au sens de CI §7.
2. **`ca-west-1` (Calgary)** : seule autre région AWS au Canada, à plus de 3 000 km ; données au Canada (ENF-02).
3. **Centre de données au Québec, hors AWS** (copie hors ligne chiffrée) : seule réponse si le client refuse Calgary (Q-05).
   Elle impose un second fournisseur, une restauration plus lente et un RTO difficile à tenir en 4 h.

### Mode de relève
1. **Sauvegarde et restauration seulement** (copie des sauvegardes) : RPO de 24 h (sauvegarde quotidienne), car la restauration
   à un instant donné ne traverse pas les régions. Incompatible avec le RPO de 5 min.
2. **Veille réduite** (*pilot light*) :
   - données répliquées en continu (réplique de lecture RDS, réplication S3, copies des sauvegardes, secrets) ;
   - réseau prêt ;
   - calcul déployé sur décision par Terraform.

   RPO de quelques secondes (retard de la réplique) ; RTO budgété à environ 2 h 30 (plan de relève §4), dominé par la
   décision, la promotion de la base, le déploiement des tâches et le changement de DNS chez le client.
3. **Veille chaude** (*warm standby*) : la veille réduite, plus le calcul démarré au minimum. Elle gagne de 10 à 20 minutes de
   RTO, au prix d'un second répartiteur, de NAT et de tâches facturés en permanence, sans exigence qui le demande.
4. **Actif-actif** (Aurora Global Database, écriture dans les deux régions) : il change de moteur de base et ajoute la gestion
   des conflits d'écriture et la cohérence de la RLS entre régions. Hors de proportion pour 50 utilisateurs simultanés (ENF-12).

### Déclenchement de la bascule
1. **Automatique**, sur alarme : une partition réseau entre les régions peut promouvoir la réplique alors que la production
   écrit encore. On aurait alors deux bases divergentes (*split brain*), c'est-à-dire la perte de données que CI §7 interdit.
2. **Décidée par une personne**, la responsable de l'incident S1, selon une procédure écrite et exercée chaque année.

### Organisation du code Terraform
1. **Tout dans la racine principale**, la bascule par une variable : pendant un sinistre, `terraform plan` doit rafraîchir les
   ressources de la région principale, qui ne répond plus ; l'état lui-même est stocké dans cette région.
2. **Racine de bascule autonome** (`infra/terraform/releve/`) :
   - son état est dans la région de relève ;
   - elle retrouve par leur nom les ressources de veille créées par la racine principale ;
   - elle n'appelle jamais la région principale.

## Décision

- **Région de relève `ca-west-1`** (option 2). La variable `region_releve` n'admet qu'une région canadienne distincte de la
  région principale. Si le client refuse Calgary (Q-05), l'option 3 fera l'objet d'un nouvel ADR.
- **Veille réduite** (option 2), obligatoire en production : Terraform refuse `releve_inter_regions = false` en production.
  - **Base** : réplique de lecture inter-régions chiffrée par une clé de la région de relève. Elle est Multi-AZ en production,
    avec ses sauvegardes actives, pour qu'une base promue soit aussitôt hautement disponible et restaurable. Son retard est
    sous alarme à 2 min (seuil < RPO).
  - **Documents** : réplication S3 avec contrôle du délai (RTC, 15 min), suppressions comprises ; versionnement des deux côtés.
  - **Sauvegardes** : chaque point de restauration est copié dans un coffre de la région de relève, verrouillé en production
    (mode gouvernance).
  - **Secrets** : répliques Secrets Manager. Le secret du propriétaire, géré par RDS, n'est pas répliqué ; il est régénéré dans
    la région de relève à la promotion.
  - **Réseau** : VPC de relève à trois étages, sans NAT ; la racine de bascule l'ajoute.
- **Bascule décidée par une personne** (option 2). Elle suit [plan-de-releve.md](../exploitation/plan-de-releve.md) : promotion,
  `terraform apply` de la racine de bascule, changement du CNAME.
- **Racine de bascule autonome** (option 2). La configuration de l'API (variables et secrets) vient d'un **module partagé**
  (`modules/configuration_api`) appelé par les deux racines, pour qu'une variable ajoutée en production ne manque jamais à la
  relève. Le pare-feu applicatif de relève reprend les règles de la production. Les deux racines vérifient, par `terraform test`,
  les noms et priorités des règles contre **une même liste littérale**, et les noms des ressources de veille contre une autre :
  un changement d'un côté oblige à mettre à jour la liste, donc à voir l'autre côté. Ce n'est pas une parité automatique ; un
  module de pare-feu partagé la rendrait telle (reporté, voir Conséquences).
- **Sonde de disponibilité depuis la région de relève**, pour qu'une panne de la région principale reste visible. Ses alarmes
  publient dans un sujet de la région de relève, qui a les mêmes destinataires que celui de la région principale.

## Conséquences

- **Aucune perte** :
  - la perte d'une zone n'en cause aucune (Multi-AZ synchrone) ;
  - un sinistre régional peut perdre les transactions des dernières secondes non répliquées (réplication asynchrone).

  L'exercice annuel mesure ce retard. L'écart avec la lettre de CI §7 (« aucune perte ») est signalé au client et doit
  être tranché avec lui (définition du niveau de service en mode désastre, CI §7).
- **Coût** de la veille en production : une seconde instance RDS Multi-AZ, le stockage S3 répliqué, les copies de sauvegarde et
  une clé KMS. Aucune NAT, aucun répartiteur ni aucune tâche hors bascule.
- **Retour à la normale** : il demande de recréer une réplique depuis la relève vers `ca-central-1`, puis une bascule planifiée
  hors des heures de soutien (CI §8 : mise en production hors 7 h-18 h). La procédure est écrite ; elle n'est pas automatisée.
- **Dépendances hors région** à vérifier à chaque exercice :
  - le registre des images (`ghcr.io`) ;
  - le fournisseur d'identité du client ;
  - le tunnel IPsec vers les annuaires (F3), qui doit avoir une extrémité en `ca-west-1` ;
  - les listes blanches du client, qui doivent connaître les adresses de sortie de la relève (sortie `sorties_nat`).
- Le récepteur MLLP hérité du socle n'est pas repris en relève : l'intégration HL7 ne fait pas partie de VinaFoodService.
- **Reportés** :
  - module de pare-feu partagé par les deux racines ;
  - verrou des coffres en mode conformité et copie vers un compte distinct (à décider avec le client) ;
  - supervision synthétique **par tenant** et supervision des files métier (boîtes d'envoi, synchronisations en conflit,
    connecteurs), prévues par 06_deploiement.md §6 : la sonde de VF-33 ne vise que `/sante`. Elles reviendront à VF-14 (alertes)
    et VF-15 (synchronisation), avec leurs métriques.
- **Numérotation** : 0107 à 0109 sont laissés aux stories menées en parallèle (VF-01a) pour éviter une collision de numéros.
- **Q-05** : si le client refuse Calgary, l'option 3 s'écarte du repli prévu par 06_deploiement.md §2 (seconde zone et copie
  hors ligne au Québec), car une seconde zone ne couvre pas un sinistre régional ; un nouvel ADR tranchera.
