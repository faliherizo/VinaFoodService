# ADR 0112 — Prix en ajout seul, listes de prix chargées par fichier contrôlé, quarantaine

- **Statut :** Accepté · **Date :** 2026-12-04 · **Story :** [VF-03](../stories/VF-03.md) · **Exigences :** EF-09 (prix par
  denrée et par fournisseur, plusieurs prix par denrée, chargement automatisé), EF-43 (prix convenus au contrat
  d'approvisionnement), ENF-05 (édition concurrente), ENF-24 (isolement entre tenants), ENF-35 (aucune référence statique),
  ENF-11 (moindre privilège)
- **S'appuie sur :** [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (verrou optimiste),
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée), [ADR 0103](0103-quantites-unites-et-conversions.md)
  (décimaux `BigDecimal`), [ADR 0107](0107-portee-d-organisation-restriction-des-permissions-effectives.md) (portée d'organisation)

## Contexte

Le client exige des prix unitaires **par denrée et par fournisseur**, plusieurs par denrée, tenus à jour par un **chargement
automatisé** (EF-09). Il exige aussi des **prix convenus** au contrat d'approvisionnement, référence du contrôle des factures
(EF-43, VF-21). Le coût de revient (VF-06) lira le prix en vigueur à une date ; un prix faux ou écrasé fausserait chaque coût
calculé depuis.

Chaque semaine, un fournisseur envoie sa liste : un fichier qui vient de l'extérieur. Trois risques en découlent :
- le contenu n'est pas sûr (encodage, taille, formules d'un tableur qui s'exécuteraient à la réexportation) ;
- une erreur de saisie du fournisseur (virgule déplacée, mauvais code) ferait entrer un prix aberrant dans les coûts ;
- l'historique des prix doit rester vérifiable : à quel prix tel article était-il le jour où un menu a été chiffré ?

## Facteurs de décision

- **Intégrité** : un prix appliqué ne doit jamais être modifié ni perdu (A08 de l'OWASP).
- **Sécurité aux frontières** : le fichier est lu comme du texte, jamais évalué ; ses ressources sont bornées (A03, A04).
- **Explicabilité** : un rejet dit quelle ligne et quelle colonne corriger.
- **Séparation des tâches** : charger une liste n'est pas l'accepter.
- **Aucune référence figée** : le seuil de variation est une donnée du tenant (ADR 0005).
- **Réutilisation** : VF-28 (listes par API) et d'autres réceptions de fichiers suivront le même contrôle.

## Options considérées

### Conservation des prix
1. **Prix courant mis à jour** (une ligne par article et fournisseur, écrasée à chaque liste) : simple à lire. L'historique
   disparaît, le coût d'un menu passé ne se recalcule plus, et une erreur écrase la bonne valeur. **Écartée.**
2. **Prix avec période explicite** (`du`, `au`) : chaque nouvelle liste doit **fermer** la période du prix précédent par un
   `UPDATE`. Une liste rejetée ou chargée hors ordre laisse des périodes à rouvrir ou des trous. **Écartée.**
3. **Prix en ajout seul, période déduite** : chaque prix appliqué est une ligne nouvelle (article, fournisseur, denrée, montant,
   en vigueur le, source, liste et ligne d'origine). Le prix en vigueur à une date se calcule ; aucune fermeture à tenir.
   **Retenue.**

### Format du fichier
1. **Multipart avec XLSX ou CSV** : un tableur porte des formules, des feuilles et des types implicites (dates, nombres
   arrondis). Il faudrait une bibliothèque de tableur, une surface d'attaque de plus (XML, archives compressées). **Écartée.**
2. **CSV en corps brut `text/csv`** : un seul format texte, aucun analyseur tiers, taille contrôlée à la lecture du flux.
   **Retenue.** Le fournisseur exporte son tableur en CSV.

### Sort d'une liste avec des lignes en erreur
1. **Application partielle** des lignes valides : la liste est un document du fournisseur à une date ; l'appliquer à moitié
   mêlerait des prix de deux périodes, sans que personne ne le voie. **Écartée.**
2. **Refus sans trace** (400) : le fournisseur ne dispose d'aucun rapport consultable après coup, et la conseillère ne voit pas
   les refus. **Écartée** pour les erreurs de ligne ; retenue pour les erreurs de **fichier** (contenu non sûr, rien n'est gardé).
3. **Liste rejetée entière, conservée avec ses seules lignes en erreur** (le rapport, en quarantaine). **Retenue.**

### Prix suspect (variation forte)
1. **Avertir seulement** : le prix entre aussitôt dans les coûts. **Écartée.**
2. **Rejeter la liste** : un seul prix réellement augmenté bloquerait toute la liste. **Écartée.**
3. **Quarantaine ligne par ligne**, au-delà d'un seuil du tenant, jusqu'à examen. **Retenue.**

### Où contrôler le fichier
1. **Dans `tarification`** : chaque module qui recevra un fichier réécrirait le même contrôle. **Écartée.**
2. **Module `integration`**, qui publie un port de lecture de fichiers tabulaires. **Retenue.**

### Portée d'organisation
1. **Ouvrir au fournisseur ses propres listes dès maintenant** : il faudrait savoir à quelle organisation l'utilisateur
   appartient. Le module `identite` le sait, mais ne l'expose par aucun port commun ; lire ses tables violerait l'isolation des
   modules. **Reportée.**
2. **Ouvrir à toute permission, même restreinte à des sites** : un chef de site verrait les prix de tous les fournisseurs du
   tenant, un fournisseur ceux de ses concurrents. **Écartée.**
3. **Échec fermé** : la tarification n'est ouverte qu'aux permissions valant pour **tout le tenant**. **Retenue** jusqu'à la
   décision en attente (voir Conséquences).

## Décision

- **Prix en ajout seul** (table `tarification.prix`). Le rôle applicatif n'a que `SELECT, INSERT` sur `prix`, `prix_convenu`,
  `site_contrat` et `erreur_ligne_prix`. Il a un `UPDATE` **par colonne** sur l'état et les compteurs d'une liste, le statut et
  l'examen d'une ligne, la version d'un contrat et le seuil. **Aucun `DELETE`** sur le schéma.
  - Le **prix en vigueur** d'un article à une date est le dernier entré en vigueur au plus tard ce jour ; à date égale, le
    dernier ajouté (colonne `rang`, identité croissante). L'index `prix_en_vigueur_ix (locataire_id, article_id,
    en_vigueur_le DESC, rang DESC)` le sert par `DISTINCT ON`.
  - Une liste n'a pas de date de fin : sa période se termine la veille de la liste suivante, non rejetée, du même fournisseur.
    Cette fin est calculée à la lecture (« Remplacée »).
  - Montants `NUMERIC(14, 4)` (`BigDecimal`), positifs, au plus 1 000 000, dans la devise unique du tenant.
- **Chargement par fichier CSV**, corps brut `text/csv` (415 sinon). Le contrôle du fichier entier (400 sur le champ
  `fichier`, rien n'est conservé) exige :
  - au plus **1 Mio** : le contrôleur lit au plus taille + 1 octet du flux, et un octet de trop suffit à refuser ;
  - un encodage **UTF-8 strict** (décodeur qui signale toute séquence invalide), BOM toléré ;
  - un en-tête `code_produit` et `prix` (casse et espaces ignorés), séparés par `;` ou `,` (le séparateur est celui de
    l'en-tête) ;
  - au plus **5 000 lignes** de données.
- **Lignes** : chaque ligne est lue seule ; un champ peut être entre guillemets (`""` pour un guillemet), mais aucune valeur ne
  s'étend sur plusieurs lignes. Une valeur qui commence par `=`, `+`, `-`, `@`, une tabulation ou un retour est **refusée**
  (`integration.ligne.formule`) : aucune formule n'est évaluée ni réexportée.
- **Une ligne en erreur rejette la liste entière.** La liste est conservée à l'état `REJETEE` avec ses seules lignes en erreur
  (codes par colonne, valeurs tronquées à 40 caractères) : c'est le rapport, en quarantaine. Aucun prix n'est appliqué ; la
  réponse est 201, et le fournisseur corrige puis recharge.
- **Contrôle de variation** : variation = (nouveau − ancien) / ancien, ancien = prix en vigueur à la date de la liste. Une
  variation au-delà du **seuil du tenant** met la ligne `EN_QUARANTAINE` ; la liste est alors `EN_EXAMEN`.
  - Le seuil est un entier de 1 à 1 000 %, à **25 % par défaut** (version 0, dans le code), paramètre versionné (ADR 0040).
  - Une ligne en quarantaine s'**accepte** (son prix s'ajoute) ou se **rejette** avec un motif de 3 à 200 caractères, sur la
    version lue de la liste (`If-Match`). L'examinateur et l'instant sont retenus ; la liste devient `APPLIQUEE` quand plus aucune
    ligne n'attend.
- **Listes, contrats et seuil versionnés** (ADR 0040) : `If-Match` exigé (428), version dépassée 409.
- **Module `integration`** : il publie le port `LectureFichiersTabulaires` (`lireCsv(contenu, colonnes)`), réutilisable par tout
  module qui reçoit un fichier tabulaire. Le lecteur (`LecteurCsv`) est du domaine pur ; `tarification` y accède par sa couche
  anticorruption `FichiersListePrix`.
- **Trois permissions** :
  - `tarification.lire` : lectures ;
  - `tarification.charger` : chargement d'une liste ;
  - `tarification.ecrire` : examen, contrats, prix convenus, seuil.

  Qui charge une liste ne l'accepte pas lui-même.
- **Portée en échec fermé** : `PorteeTarification` n'ouvre une commande ou une lecture qu'à une permission valant pour tout le
  tenant. Un utilisateur dont la permission est restreinte à des sites (chef de site, prestataire) ou ne vaut sur aucun
  (fournisseur) reçoit 403 `tarification.portee.refusee`.

## Conséquences

- **Positives** :
  - historique complet et vérifiable : le coût d'un menu passé se recalcule au prix de son jour ;
  - aucun prix suspect n'entre dans un coût avant examen ;
  - la base elle-même refuse la modification et la suppression d'un prix, même si le code se trompait ;
  - un rapport par ligne et par colonne, consultable après coup ;
  - le contrôle de fichier sert déjà à VF-28 et aux réceptions suivantes.
- **Négatives** :
  - la table `prix` ne fait que croître (≈ 80 lignes par liste et par semaine, soit environ 4 000 prix par fournisseur et par
    an) : la conservation suivra les durées du tenant (`retention`) ;
  - le fournisseur doit exporter en CSV : **XLSX non pris en charge** ;
  - au-delà de 1 Mio ou de 5 000 lignes, la liste se découpe : un traitement **asynchrone** (« En contrôle ») viendra avec
    VF-28 si les listes par API l'exigent ;
  - un prix convenu est lui aussi en ajout seul : l'**avenant** (modification d'un prix convenu) et le contrôle des factures
    relèvent de VF-21 ;
  - un code inconnu ne s'apparie pas depuis la quarantaine : la conseillère ajoute l'article à la denrée (VF-02), puis recharge ;
  - le prix en vigueur est lu pendant le contrôle, puis la liste est ajoutée : deux chargements simultanés du même fournisseur
    peuvent comparer leurs lignes au même ancien prix. Le verrou consultatif `(tenant, fournisseur)` qui sérialise lecture et
    ajout relève de **VF-03c**.
- **Décision en attente (portée) — VF-03b** : le fournisseur (« ses listes »), le prestataire et le chef de site (« prix de ses
  sites ») restent exclus (403, échec fermé). Il faut exposer l'**organisation de l'utilisateur** par un port commun, implémenté
  par `identite`, après VF-26. `PorteeTarification` ouvrira alors au fournisseur ses seules listes avec `tarification.charger`,
  sans `tarification.ecrire`, et au chef de site les prix de ses sites. La story **VF-03b** porte ce changement ; elle dépend de
  VF-26 et de VF-03.
- **Devise** : un montant est dans la devise unique du tenant ; plusieurs devises demanderaient un nouvel ADR.
