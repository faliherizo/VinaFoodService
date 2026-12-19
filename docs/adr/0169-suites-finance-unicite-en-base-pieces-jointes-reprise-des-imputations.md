# ADR 0169 — Suites finance : unicité en base des demandes en cours, pièces jointes analysées, alertes de budget, file de reprise des imputations, rechargement comptable complet

- **Statut :** Accepté · **Date :** 2026-12-19 · **Story :** [VF-41](../stories/VF-41.md) · **Exigences :** EF-43, EF-47, EF-51,
  EF-56 ; ENF-04, ENF-11, ENF-12, ENF-24, ENF-35
- **Précise :** [ADR 0148](0148-demandes-de-credit-et-de-charge-machine-a-etats-et-double-controle.md) (une demande en cours par
  ligne), [ADR 0149](0149-alertes-metier-calculees-a-la-lecture-registre-de-sources.md) (registre de sources d'alertes),
  [ADR 0160](0160-journal-budgetaire-abonnes-apres-validation-et-previsionnel-calcule.md) (abonné en échec journalisé seulement),
  [ADR 0161](0161-connecteur-financier-strategies-correspondances-et-boite-d-envoi-comptable.md) et
  [ADR 0162](0162-chargements-comptables-quarantaine-et-fraicheur.md) (chargements depuis le dernier succès),
  [ADR 0117](0117-photographies-de-recette-port-de-stockage-reencodage-sans-exif.md) (stockage et analyse des photographies)

## Contexte

VF-21, VF-22 et VF-27 ont laissé des suites au carnet :

1. « Une demande en cours par ligne » n'était vérifiée qu'en application : deux préparations simultanées passaient.
2. Une demande de crédit ou de charge n'avait pas de pièce justificative ; le contrôle de la semaine ne s'exportait pas.
3. Le module `finance` publiait les seuils et le statut de consommation des budgets, mais le registre d'alertes du pilotage
   n'avait pas de source « budget ».
4. Un abonné d'imputation budgétaire en échec (après validation) n'était que journalisé : le fait suivant du même achat
   rattrapait le journal, mais une demande émise ou une charge interne n'a pas de fait suivant.
5. Un chargement comptable ne relisait que les lignes modifiées depuis le dernier succès : une ligne en quarantaine dont on
   corrige la correspondance n'était plus jamais relue si le système comptable ne la modifiait pas. Une correspondance
   `ARTICLE` acceptait n'importe quel identifiant. Les tirs de mesure n'avaient pas de système comptable.

## Décisions

### 1. Unicité par index unique partiel sur les lignes figées

`ligne_ajustement` reçoit `facture_id` (copie de l'origine de sa demande) et `en_cours` ; l'index unique partiel
`(locataire_id, facture_id, denree_id) WHERE en_cours` rend la règle indépassable. Le refus d'une demande passe `en_cours` à faux
dans la même écriture que son suivi (seule colonne modifiable de la table). L'adaptateur traduit la violation d'unicité en
`LigneDejaDemandee` (409) ; la vérification applicative reste, pour un refus sans aller-retour dans le cas courant.

Options écartées : **table de réservation** séparée (une table et un `DELETE` de plus pour le même effet) ; **verrou consultatif**
par facture (ne protège que les chemins qui le prennent, invisible au schéma) ; **index partiel sur la demande** (l'état est sur
la demande, la denrée sur la ligne : un index ne couvre pas deux tables).

### 2. Pièces jointes : analyse du contenu et stockage de binaires du socle

Comme les photographies (ADR 0117), le type se reconnaît **par les octets** (PDF, JPEG, PNG), la taille est bornée (5 Mio) et
jugée avant le format ; un PDF qui porte du contenu actif (`/JavaScript`, `/JS`, `/Launch`, `/EmbeddedFile`, `/RichMedia`) est
refusé. Les images ne sont pas réencodées : la pièce est une preuve, elle doit rester identique (empreinte SHA-256 conservée). Le
binaire est rangé sous une clé faite des seuls identifiants (`pieces-jointes/{tenant}/{demande}/{pièce}`) par un **stockage de
binaires du socle** (`commun.infrastructure.stockage`), fichiers ou objet S3 selon la configuration
(`vinafood.pieces-jointes.stockage`) ; la finance n'en connaît que son port `StockagePiecesJointes`. Les pièces sont en ajout seul
(pas de retrait), au plus 5 par demande, refusées sur une demande réglée ou refusée.

Options écartées : **réutiliser l'adaptateur des photos** (il appartient au module `recette` et réencode des images) ; **binaire
en base** (`bytea` : sauvegardes et RLS alourdies, contraire au stockage objet retenu par ADR 0117) ; **analyse antivirale
externe** (aucun service retenu par le client ; à ajouter derrière le même port).

### 3. Source d'alertes « budget » par port publié

Nouveau type `BUDGET` du catalogue (seuil en %, 1 à 100, défaut 5) et nouvelle source `SourceBudgets` inscrite au registre, sans
toucher aux autres (OCP). La finance publie `ConsommationBudgetsPubliee` : pour un ensemble de sites et un jour, budget annuel
approuvé, budget au jour, réalisé, engagé, disponible et écart, calculés par le même service de domaine que l'écran des budgets
(`ConsommationBudget`), en une lecture pour tous les sites (ADR 0163). Gravité : écart positif d'au moins le seuil →
avertissement, du double → critique (`PolitiqueGraviteAlertes.selonEcart`) ; disponible négatif → critique. Une sous-consommation
n'alerte pas. Le repère est le **mois** : une alerte traitée ne revient que le mois suivant si le dépassement persiste.

Options écartées : **réutiliser les seuils d'avertissement et critique des budgets** (VF-22) — ils classent l'écran des budgets ;
le seuil d'alerte est un réglage de notification propre au pilotage, comme pour les autres types ; **repère quotidien** (une alerte
traitée reviendrait chaque jour pour un écart qui évolue lentement).

### 4. File de reprise des imputations dans la finance

Une imputation en échec est consignée dans `finance.imputation_en_echec` (contenu typé : imputation d'achat — commande, source,
fait, pièce — ou écritures directes — fait et lignes) par une transaction propre, une fois par (source, fait). Un passage planifié,
par tenant actif, réserve les imputations dues (CTE `FOR UPDATE SKIP LOCKED` puis `UPDATE … RETURNING`, la limite s'appliquant aux lignes
verrouillées ; bail de 5 min, 50 par passage), les rejoue chacune dans
sa transaction (`REQUIRES_NEW`) et tient leur suivi selon **les règles de la boîte d'envoi comptable** (ADR 0161) : reprise à 1, 2,
4, 8, 16 min, abandon au sixième échec, relance manuelle d'une imputation abandonnée. Le rejeu est idempotent : les écritures sont
uniques par (source, fait, nature, site).

Options écartées : **passer par la boîte d'envoi comptable du module `integration`** — elle n'existe que si un connecteur actif
assure l'échange et porte des envois vers l'extérieur ; y mettre une écriture interne ferait dépendre le journal budgétaire du
connecteur et inverserait la dépendance (`integration` appellerait la finance pour écrire son propre journal) ; **événements
persistés génériques** (outbox de tous les abonnés du socle) : changement transversal, hors de cette story ; **réessai immédiat en
boucle** dans l'abonné : bloque le fil de la requête et n'absorbe pas une indisponibilité de plusieurs minutes.

### 5. Chargement complet, article vérifié, serveur comptable simulé

`complet=true` (manuel seulement) lit l'échange sans `depuis` ; les lignes déjà importées sont comptées « déjà présentes » par la
cible, les lignes rejetées dont la correspondance a été corrigée sont importées. Le chargement consigne `complet`. Une
correspondance `ARTICLE` exige une denrée du tenant, lue par le port `DenreesComptables` de l'intégration, que **le catalogue
sert** (`catalogue.infrastructure.integration`, comme la cible de reprise des denrées) : le catalogue dépend déjà de l'intégration,
l'inverse formerait un cycle entre modules ; l'identifiant passe dans la vue `DenreeDesigneeVue`, jamais en `UUID` brut. Le
profil `perf` offre une stratégie `simulation` (dans le processus, sans réseau) aux volumes et à la latence paramétrables
(`vinafood.integration.comptable.simulation.*`) : les tirs mesurent l'import, la quarantaine et la boîte d'envoi sans dépendre
d'un système externe ; elle n'est jamais assemblée hors du profil `perf`.

Option écartée : **serveur HTTPS simulé lancé par l'API** (certificat d'essai à faire approuver par le client HTTP de production,
hôte local refusé par la protection SSRF hors du profil local) ; le chemin HTTP de la stratégie SAP reste éprouvé par sa suite
de contrat contre le serveur simulé des essais.

## Conséquences

- Positives : règle d'unicité garantie par la base ; pièces justificatives bornées et analysées ; une imputation ne se perd plus
  et son état se lit ; dépassement de budget visible au tableau de bord et dans la liste des alertes ; quarantaine réellement
  rejouable ; tirs de mesure du connecteur financier sans dépendance externe.
- Négatives : une table de plus à purger (binaire hors base : purge du stockage à la destruction du tenant) ; deux tâches
  planifiées par tenant actif au lieu d'une ; le stockage des photos et celui des pièces coexistent jusqu'à une refonte.
- Hors de cette décision : devise étrangère (Q-33), changement de prestataire en cours d'exercice (Q-34), réponse du fournisseur
  par un portail (Q-31), hypothèses SAP BTP (Q-06) ; la demande refusée **ne contrepasse pas** son ajustement (décision
  maintenue).
