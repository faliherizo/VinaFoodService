# ADR 0136 — Reprise des données : cibles publiées par les modules, lots validés sans écrire, application rejouable par clé naturelle

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-29](../stories/VF-29.md) · **Exigence :** EF-59
- **S'appuie sur :** [ADR 0002](0002-ddd-clean-architecture-paquets.md) (paquets), [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue), [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md)
  (portée), [ADR 0112](0112-prix-en-ajout-seul-listes-chargees-et-quarantaine.md) (listes de prix et quarantaine),
  [ADR 0113](0113-versions-de-recette-immuables-allergenes-calcules-mise-a-l-echelle.md) (versions de recette),
  [ADR 0123](0123-journal-des-mouvements-d-inventaire-en-ajout-seul.md) (point d'entrée idempotent de l'inventaire)

## Contexte

À l'implantation, le client reprend ses données existantes : denrées, prix des fournisseurs, recettes, quantités d'ouverture de
l'inventaire (EF-59). Il veut un gabarit par type, une validation qui n'écrit rien et dit, ligne par ligne et champ par champ,
quoi corriger, puis une application qu'on peut rejouer sans doublon. Le module `integration` lit déjà les fichiers aux frontières
(VF-03, `LecteurCsv`) ; la tarification dépend de lui pour cela. Chaque donnée reprise appartient à un autre module, qui la
valide et l'écrit par ses commandes publiées (règle 5 : jamais les tables d'un autre module).

## Options

Dépendances : (a) `integration` appelle les commandes de chaque module cible — cycle avec la tarification, et `integration`
connaîtrait tous les modules ; (b) **port publié `integration.application.port.CibleReprise`, implémenté par chaque module cible
dans son infrastructure** (`<module>.infrastructure.integration.adaptateur.Reprise…Adaptateur`) et recueilli comme une liste :
`integration` n'en nomme aucun, un type s'ajoute par une classe (OCP).

Idempotence : (i) empreinte du fichier ; (ii) table de correspondance des lignes déjà écrites ; (iii) **clé naturelle propre à
chaque type**, vérifiée par la cible au moment d'appliquer : code de la denrée ; fournisseur, code produit et date (un prix égal
au prix en vigueur ce jour-là est déjà présent) ; nom du mets normalisé (`NomMets.cle`) ; site et denrée pour l'ouverture.

Transaction : (1) une par ligne ; (2) **une par lot** (`UniteDeTravailReprise`, `TransactionTemplate`), à laquelle les
commandes transactionnelles des cibles se joignent ; une erreur imprévue annule tout le lot.

Lot : (A) éphémère (le rapport seulement) ; (B) **conservé** : fichier (≤ 1 Mio) dans sa propre table, verdict et erreurs de
chaque ligne (colonne, code — jamais la valeur saisie), version d'agrégat ; rejouable depuis tout état.

## Décision

**(b), (iii), (2), (B).**
- `CibleReprise` publie son gabarit (colonnes fr-CA, qui font foi, et en-CA ; clé naturelle ; rang), `valider` (n'écrit rien) et
  `appliquer` (écrit les seules lignes encore absentes) ; elle rend un verdict par ligne, dans l'ordre : à appliquer, déjà
  présente, appliquée, rejetée avec ses erreurs. Une suite de contrat l'éprouve contre chaque cible.
- Le fichier est contrôlé aux frontières par `LecteurCsv.lireSelonEntetes` (1 Mio, UTF-8, 5 000 lignes, en-tête fr-CA ou en-CA,
  formules refusées) ; une ligne illisible va quand même à la cible, seule à savoir comment les lignes se regroupent (recettes).
- Application : `If-Match` (version lue) **et** verrou de ligne sur le lot ; le fichier conservé est relu et revalidé dans la
  transaction ; les verdicts remplacent les précédents, la version avance.
- Permissions `integration.lire` et `integration.reprendre` (administrative), exigées **sur tout le tenant** (une permission limitée
  à des sites rend 403 `integration.reprise.portee-refusee`) ; chaque commande des cibles contrôle en plus sa propre permission.
- Journal : `@ModificationConfiguration` sur la validation et l'application (auteur, instant, lot, taille du fichier en octets).
- Cibles livrées : denrées (`CreerDenreeGestionnaire`), prix (liste par fournisseur et par date chargée par
  `ChargerListePrixGestionnaire`, donc soumise au seuil de quarantaine du tenant), recettes (création, brouillon, activation
  facultative ; une ligne fautive rejette la recette entière, une ligne sans nom de mets rejette le lot).

## Conséquences

- **Positives** : aucune table d'un autre module n'est lue ni écrite ; aucun cycle ; un nouveau type de données se reprend par
  une classe dans son module ; rejouer un lot ne duplique rien ; le rapport se télécharge à tout moment.
- **Négatives** :
  - une ligne appliquée peut être mise en quarantaine par la tarification (variation au-delà du seuil) : le lot la dit appliquée,
    la quarantaine la montre ;
  - une recette déjà au bottin n'est ni comparée ni mise à jour (clé = nom) ;
  - le fichier reste en base tant que le lot existe : sa durée de conservation est à fixer avec la rétention ;
  - le message `integration.fichier.entete` hérité de VF-03 nomme encore les colonnes d'une liste de prix.
- **Reportée** : la cible « inventaire d'ouverture » (entrée d'origine `REPRISE` par `EnregistrerMouvementGestionnaire`, coût
  d'ouverture) exige une nouvelle valeur `TypeOrigine.REPRISE` dans le domaine de l'inventaire ; ce domaine était en cours de
  modification par VF-12 et VF-23, la cible sera ajoutée après leur fusion — une classe `RepriseInventaireAdaptateur` dans
  `inventaire.infrastructure.integration.adaptateur`, sans autre changement de `integration`.
- **Complément (VF-49, 20 déc. 2026)** : la cible « inventaire d'ouverture » est livrée comme prévu
  (`inventaire.infrastructure.integration.adaptateur.RepriseInventaireAdaptateur`, `TypeOrigine.REPRISE`). Clé naturelle : site,
  denrée et numéro de lot, d'où un identifiant d'origine dérivé (UUID nommé) que la contrainte `mouvement_origine_uk` rend unique.
  Un site qui porte déjà un mouvement d'une autre origine refuse l'ouverture (hypothèse Q-49-1 de [VF-49](../stories/VF-49.md)).
- **Complément (VF-64, 21 déc. 2026)** : date d'ouverture facultative, saisie au dépôt et conservée avec le lot
  (`lot_reprise.date_ouverture`).
  - Le port `CibleReprise` reçoit les options du lot (`OptionsRepriseVue` : activation, date d'ouverture) au lieu du seul booléen ;
    le gabarit publie si le type se date. Une option refusée lève `ValidationEchouee` : le lot n'est pas conservé.
  - Écarté : une colonne de plus au fichier. Elle permettrait plusieurs dates pour un même site et changerait un gabarit déjà
    distribué ; la date d'ouverture vaut pour tout le lot.
  - La clé naturelle ne contient pas la date : recharger le même fichier à une autre date ne double rien.
  - Période close : l'inventaire publie le port `PeriodesCloses`, `pilotage` l'implémente avec la clôture de l'ADR 0167 (mois civil et
    délai du tenant). L'appel direct de `pilotage` par `inventaire` formerait un cycle. Cette clôture ne faisait que signaler ; elle
    borne désormais aussi l'ouverture ([VF-64](../stories/VF-64.md), Q-64-1).
  - Conséquence : un complément du même site porte la date de sa première ouverture, ou une date antérieure ; sans date, chargé un
    autre jour, il est refusé (VF-49 l'acceptait ; Q-64-2).
