# ADR 0113 — Versions de recette immuables, allergènes calculés, mise à l'échelle par un seul arrondi

- **Statut :** Accepté · **Date :** 2026-12-04 · **Story :** [VF-04](../stories/VF-04.md) · **Exigences :** EF-01 (une seule
  recette active par mets), EF-03 (recette complète, allergènes du référentiel), EF-04 (portions, rendement), EF-05 (mise à
  l'échelle avec conversion d'unités), EF-07 (photographies, reportée à VF-04b) ; ENF-05, ENF-24, ENF-35
- **S'appuie sur :** [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (verrou optimiste),
  [ADR 0103](0103-quantites-unites-et-conversions.md) et [ADR 0108](0108-conversions-par-denree-vers-l-unite-principale.md)
  (quantités et conversions par denrée), [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée),
  [ADR 0107](0107-portee-d-organisation-restriction-des-permissions-effectives.md) (portée d'organisation)

## Contexte

Le client exige un bottin de recettes **standardisées** : une seule recette active par mets, vérifiée par le système (EF-01,
exigence minimale). Toutes les cuisines suivent la version active ; les menus (VF-08), les commandes (VF-09), la production
(VF-13) et le coût de revient (VF-06) la liront. Une recette évolue pourtant : le chef propose une amélioration, la conseillère
l'approuve. Il faut pouvoir dire, après coup, quelle version un menu servait.

Trois autres questions structurent le module :
- les **allergènes** d'une recette (EF-03) : une erreur expose un travailleur à une réaction grave ;
- la **mise à l'échelle** (EF-05) : 148 portions d'une recette de base de 50, dans l'unité de la recette et dans celle du
  stock, sans dérive d'arrondi ;
- les **photographies** (EF-07) : un binaire venu de l'extérieur, avec ses métadonnées (EXIF : lieu, appareil, auteur).

## Facteurs de décision

- **Intégrité** : une version servie ne change plus (A08) ; « une seule active » tient même sous concurrence.
- **Sécurité alimentaire** : les allergènes affichés suivent l'état réel des denrées.
- **Exactitude** : `BigDecimal` partout (ADR 0103), un arrondi au plus, une conversion jamais supposée.
- **Séparation des tâches** : proposer n'est pas approuver.

## Options considérées

### Versions
1. **Recette modifiée sur place** (une seule ligne, historique au journal) : le contenu d'une recette servie hier se perd ; le
   chef modifierait la recette que toutes les cuisines suivent. **Écartée.**
2. **Une recette par version** (le mets regroupe des recettes) : l'unicité « une active par mets » se vérifie entre agrégats, donc
   hors de toute transaction de domaine. **Écartée.**
3. **Agrégat `Recette` portant ses versions** : au plus un **brouillon** modifiable et au plus une version **active** ; activer
   le brouillon remplace l'active (`REMPLACEE`), qui ne change plus. **Retenue.**

### Garantie de l'unicité
1. **Domaine seul** : deux activations concurrentes de deux brouillons d'une même recette sont déjà sérialisées par le verrou
   optimiste ; deux recettes au même nom ne le sont pas. **Insuffisante.**
2. **Domaine et base** : index unique sur le nom normalisé du mets ; contraintes d'exclusion **différées** (une active, un
   brouillon par recette), puisque l'activation change deux lignes dans la même transaction ; déclencheurs qui refusent toute
   écriture du contenu d'une version non brouillon. **Retenue.**

### Allergènes
1. **Saisis sur la recette** : double saisie, divergence certaine avec le catalogue. **Écartée.**
2. **Calculés et figés à l'activation** : une denrée corrigée au catalogue (un allergène oublié) laisserait toutes ses recettes
   fausses. **Écartée.**
3. **Calculés à la lecture**, depuis les denrées des ingrédients (port publié `RepertoireDenrees`) : union, `CONTIENT` l'emporte
   sur `TRACES`, chaque allergène nomme ses denrées. Le filtre « allergène exclu » du bottin demande au catalogue les denrées qui
   contiennent l'allergène, puis exclut en base les recettes qui les emploient. **Retenue.**

### Mise à l'échelle et unités
1. **Facteur arrondi, puis multiplié** : 148 / 50 = 2,96 est exact, mais 100 / 3 ne l'est pas ; l'erreur se multiplie par chaque
   quantité. **Écartée.**
2. **Un seul arrondi** : quantité × portions / portions de base (et × facteur de conversion pour l'unité principale), arrondi au
   millième, demi supérieur, à l'affichage seulement (ADR 0103) ; le facteur n'est affiché qu'à titre indicatif (4 décimales).
   **Retenue.**
3. Une unité d'ingrédient est l'unité principale de sa denrée ou l'une de ses conversions (ADR 0108). Une conversion disparue
   après la saisie est signalée (`conversionAbsente`), et l'activation la refuse.

### Photographies (décision prise, livraison reportée à VF-04b)
- Binaire hors de la base, derrière un **port de stockage** du module (adaptateur de fichiers local en développement, stockage
  objet chiffré en infonuagique), clé `tenant/recette/photo` faite d'identifiants générés, jamais d'un nom fourni.
- Type contrôlé par **octets magiques** (JPEG, PNG ; le type déclaré ne fait pas foi), taille bornée, dimensions lues **avant**
  décodage (bombe de décompression), image **réencodée** : aucune métadonnée EXIF n'est conservée.
- Lecture par une route authentifiée (`nosniff`, `Content-Disposition: inline`) ; texte de remplacement obligatoire.

## Décision

- Agrégat `Recette` (nom du mets unique dans le tenant, type de plat, versions numérotées de 1 à 99). Une version est
  `BROUILLON`, `ACTIVE` ou `REMPLACEE` ; seul le brouillon se modifie ; une nouvelle version copie l'active.
- Base : `recette_mets_uk`, `version_active_ux` et `version_brouillon_ux` (`EXCLUDE … DEFERRABLE INITIALLY DEFERRED`),
  déclencheurs `version_recette_immuable` et `ligne_version_immuable`, aucun `DELETE` sur les recettes et les versions.
- Allergènes calculés à la lecture ; mise à l'échelle par un seul arrondi ; unités convertibles seulement.
- Quatre permissions : `recette.lire`, `recette.ecrire` (mets), `recette.proposer` (brouillon), `recette.approuver`
  (activation, portée de tout le tenant). Lire, écrire et proposer s'ouvrent sur au moins un site : le nom et le type
  de plat ne changent pas ce qui est servi, et un brouillon n'est servi nulle part avant son activation ; seule l'activation
  change ce que mangent tous les sites, d'où la portée du tenant entier. Si le client veut réserver le renommage d'un mets
  partagé à la portée du tenant, `PorteeRecetteAdaptateur` l'étend à `recette.ecrire` sans autre changement.
- La recherche d'exclusion par allergène est bornée à 6 000 denrées (`RepertoireDenrees.IDENTIFIANTS_MAX`) et échoue au-delà
  (422 `catalogue.denrees.lecture-trop-vaste`) plutôt que de tronquer la liste : un filtre tronqué montrerait comme sûre une
  recette qui contient l'allergène.
- Une denrée retirée du catalogue est refusée à l'enregistrement du brouillon comme à l'activation, même si le brouillon la
  portait déjà : contrairement à une valeur de référentiel retirée (tolérée si déjà portée), elle ne peut plus être achetée.

## Conséquences

- (+) EF-01 tient en base comme dans le domaine ; une version servie se relit telle qu'elle était.
- (+) Les allergènes affichés suivent toujours le catalogue ; aucune double saisie.
- (+) Quantités exactes pour toute taille de lot.
- (−) Chaque lecture d'une recette consulte le catalogue (une requête par page ou par fiche, bornée à 6 000 denrées).
- (−) Les allergènes d'une version passée ne sont pas figés : « quels allergènes affichait-on le jour du service » demande une
  story de traçabilité.
- (−) Un brouillon ne s'abandonne pas encore : il se corrige jusqu'à l'activation.
