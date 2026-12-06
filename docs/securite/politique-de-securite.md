# Politique de sécurité de l'information — VinaFoodService

Éditeur : Vina IT Solution inc. · Exigence : ENF-23 (gouvernance : cadre de contrôles, rôles, gestion des risques, ententes du
personnel, habilitations, obligations légales ; responsable de la sécurité désigné). Approuvée par la direction ; revue au moins
une fois par an et à chaque changement majeur (§ 9).

Documents liés : [cadre de contrôles](cadre-de-controles.md) · [registre des risques](registre-des-risques.md) ·
[plan SOC 2](plan-soc2.md) · [lieux des données](../exploitation/lieux-des-donnees.md) ·
[composantes tierces](../architecture/composantes-tierces.md) · [procédure des sévérités](../exploitation/procedure-severites.md) ·
[plan de relève](../exploitation/plan-de-releve.md).

## 1. Objet et portée

La politique protège la **confidentialité**, l'**intégrité** et la **disponibilité** des informations que VinaFoodService traite
pour ses clients, au sens de la norme ISO/IEC 27001. Elle vise :
- le service infonuagique VinaFoodService (application, infrastructure, données des tenants, sauvegardes, relève) ;
- le cycle de développement, de construction et de déploiement ;
- le personnel de l'éditeur et de ses sous-traitants, et les postes et comptes qu'ils utilisent pour le service.

Elle ne vise pas les systèmes propres au client (fournisseur d'identité, système comptable, postes et tablettes), dont il garde la
responsabilité (§ 3).

## 2. Principes

1. **Refus par défaut.** Toute route, tout flux réseau, tout droit SQL et tout accès d'un membre du personnel est refusé tant qu'il
   n'est pas explicitement accordé et justifié.
2. **Isolation des tenants.** Le tenant vient du jeton ; il doit être inscrit et actif ; chaque table est soumise à une sécurité
   au niveau des lignes forcée ; un autre tenant rend « introuvable ».
3. **Moindre privilège et séparation des tâches.** Permissions codées, regroupées en rôles par le tenant ; portée d'organisation
   (donneur d'ordre, prestataire, fournisseur) ; décisions sensibles validées par une autre personne (cycle de menus, disposition
   d'archives, destruction d'un tenant, transferts intersites, demandes de crédit).
4. **Traçabilité.** Les modifications de configuration et les saisies opérationnelles sont journalisées en ajout seul ; le journal
   de configuration est chaîné par empreintes et vérifiable.
5. **Minimisation.** Seuls les renseignements personnels nécessaires sont recueillis (identité des utilisateurs, demandeur d'un
   service de traiteur) ; aucun renseignement de santé ; durées de conservation par catégorie, fixées par le tenant.
6. **Chiffrement partout.** TLS 1.2 ou 1.3 en transit ; chiffrement KMS au repos ; secrets au coffre, jamais dans le code ni en base.
7. **Lieu des données connu.** Données au Canada, région principale au Québec ; tout changement de lieu est soumis au client avant
   d'être fait ([registre](../exploitation/lieux-des-donnees.md)).
8. **Sécurité vérifiée par l'automate.** Les règles d'architecture, d'isolation et d'accès sont des essais exécutables ; une règle
   ne s'affaiblit jamais pour faire passer une construction.

## 3. Rôles et responsabilités

Les rôles sont nommés ; les personnes qui les tiennent sont désignées par écrit par la direction et communiquées au client à la
signature du contrat, puis à chaque changement.

| Rôle | Responsabilités |
|---|---|
| **Direction** | Approuve la politique, accepte les risques résiduels élevés, fournit les ressources ; désigne les titulaires des rôles ci-dessous |
| **Responsable de la sécurité de l'information** (RSI) | Répond de l'ensemble des mesures de sécurité et du respect des engagements contractuels de sécurité ; tient le cadre de contrôles et le registre des risques ; rend compte au client (rapport mensuel des incidents, rapports d'audit, plans d'action) ; pilote la démarche SOC 2 ; approuve toute exception ; assure le transfert de connaissances en fin de contrat |
| **Responsable de la protection des renseignements personnels** | Répond de la conformité à la *Loi sur la protection des renseignements personnels dans le secteur privé* (Loi 25) : évaluations des facteurs relatifs à la vie privée, registre des incidents de confidentialité, réponses aux demandes d'accès et de rectification transmises par le client |
| **Responsable de l'exploitation** | Infrastructure, sauvegardes, relève, supervision, gestion des accès privilégiés à AWS, exercice de relève annuel, astreinte |
| **Architecte (responsable du développement)** | Règles d'architecture, revue des décisions (ADR), cycle de développement sécuritaire, portes de qualité et de sécurité de la CI |
| **Développeurs** | Appliquent les normes ; revue par un pair de tout changement ; aucun accès aux données de production |
| **Personnel de soutien** | Traite les billets ; n'accède aux données d'un tenant qu'avec l'autorisation du client, pour la durée du billet, sous journalisation |
| **Comité de sécurité** (direction, RSI, exploitation, architecte) | Se réunit chaque trimestre : risques, incidents, vulnérabilités, revue des accès, avancement du plan SOC 2 |

### Responsabilités partagées avec le client

| Le client | L'éditeur |
|---|---|
| Gère son fournisseur d'identité, ses comptes (SCIM) et l'authentification forte de ses utilisateurs | Valide les jetons, impose le second facteur aux fonctions d'administration, révoque les sessions |
| Définit les rôles de son tenant, les attribue, revoit périodiquement les accès de ses utilisateurs | Fournit les permissions codées, la portée d'organisation et les listes d'accès à revoir |
| Fixe ses durées de conservation, ses seuils, ses paramètres | Applique les durées (purge, archivage, disposition approuvée) |
| Gère ses postes et tablettes (gestion de flotte, chiffrement de l'appareil) | Chiffre la file locale de la tablette et l'efface à la déconnexion |
| Autorise par écrit tout lieu des données hors du Québec et tout usage de ses données hors production | Tient le registre des lieux et n'en change pas sans approbation |
| Approuve le plan de relève et participe à l'exercice annuel s'il le souhaite | Tient le plan, l'exerce chaque année et en remet le compte rendu |

## 4. Gestion des risques

Méthode alignée sur ISO/IEC 27005 : identification des actifs et des menaces, estimation de la vraisemblance et de l'impact
(échelle de 1 à 4), traitement (réduire, transférer, éviter, accepter), risque résiduel accepté par la direction au-delà du
seuil « élevé ». Le [registre des risques](registre-des-risques.md) est revu chaque trimestre par le comité de sécurité, et
après tout incident de sévérité S1 ou S2, tout changement d'architecture structurant (ADR) et tout nouveau tiers. Les risques
qui touchent le client lui sont communiqués dès leur détection, avec le plan d'action.

## 5. Personnel

- **Engagement de confidentialité et de respect de la politique** signé avant tout accès, renouvelé chaque année ; il s'applique
  aussi aux sous-traitants, par contrat.
- **Vérification des antécédents** (judiciaires et d'emploi) avant l'attribution d'un accès aux environnements de production ou
  aux données d'un client, puis tous les 5 ans.
- **Formation** à la sécurité et à la protection des renseignements personnels à l'arrivée, puis chaque année ; formation au
  développement sécuritaire (OWASP) pour les développeurs.
- **Postes de travail** : gérés, chiffrés, verrouillage automatique, correctifs à jour ; appareils personnels interdits pour
  l'accès aux environnements de production ; principe du bureau propre.
- **Départ ou mutation** : retrait des accès le jour même ; retour du matériel ; révocation des clés et jetons.

## 6. Données et environnements

- La production est cloisonnée des autres environnements (comptes, réseaux, clés et secrets distincts).
- Aucune donnée réelle d'un client hors de la production sans son **consentement écrit** ; les environnements d'essai utilisent
  des données fictives ou anonymisées.
- Le personnel de l'éditeur n'a **aucun accès** aux données d'un tenant par défaut ; un accès nécessaire au soutien est accordé
  par le client, borné dans le temps et journalisé.
- En fin de contrat : export complet des données du tenant (portabilité), puis destruction attestée (fonction de plateforme à
  double validation) ; les sauvegardes s'éteignent à l'échéance de leur rotation.

## 7. Développement et changements

Cycle de développement sécuritaire aligné sur OWASP ASVS et ISO/IEC 27034 : conception écrite avant le code (séquence, modèle
de données, contrat, grille OWASP), revue par un pair, portes automatiques bloquantes (analyse statique, dépendances, secrets,
infrastructure, images et nomenclature), essais d'isolation et d'architecture exécutables, essais d'intrusion à chaque version
majeure. Un changement en production suit le processus de changement : essais en recette, approbation, notes de version,
retour arrière possible.

## 8. Incidents, vulnérabilités, continuité

- Incidents : [procédure des sévérités S1 à S4](../exploitation/procedure-severites.md) ; avis au client **sans délai** pour un
  incident de sécurité qui le touche ; analyse rétrospective ; registre des incidents de confidentialité (Loi 25).
- Vulnérabilités : vigie quotidienne des avis, analyse à chaque construction, balayage hebdomadaire des images en service,
  correctif selon la sévérité (critique : 7 jours ; élevée : 30 jours ; moyenne : 90 jours).
- Continuité : [plan de relève](../exploitation/plan-de-releve.md), exercé chaque année ([exercice](../exploitation/exercice-de-releve.md)).

## 9. Conformité, exceptions et revue

- Obligations légales suivies : Loi 25 (protection des renseignements personnels dans le secteur privé), *Loi concernant le cadre
  juridique des technologies de l'information*, et les lois auxquelles le client est assujetti et qu'il communique par contrat.
- Une exception à la politique est écrite, motivée, bornée dans le temps et approuvée par le RSI ; elle figure au registre des
  risques.
- La politique est revue chaque année par le RSI, approuvée par la direction et publiée dans ce dépôt (historique des versions par
  le contrôle de version).
