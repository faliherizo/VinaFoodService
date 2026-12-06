# ADR 0145 — Service de traiteur : machine à états du domaine, journal en ajout seul, sortie d'inventaire par événement

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-30](../stories/VF-30.md) · **Exigences :** EF-57 (et EF-33 pour
  l'inventaire théorique)
- **S'appuie sur :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (types de service, données du tenant),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (paramètres sur la version lue),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0123](0123-journal-des-mouvements-d-inventaire-en-ajout-seul.md) (point d'entrée idempotent de l'inventaire),
  [ADR 0131](0131-abonnes-de-l-inventaire-a-la-production-et-aux-pertes.md) (abonnés de l'inventaire, mise à l'échelle des recettes)

## Contexte

EF-57 : un résident demande un service de traiteur (type, date, heure, nombre de personnes, lieu, restrictions alimentaires) ; le
chef de cuisine ou le gérant du prestataire l'examine — accepte, refuse avec un motif ou demande une précision —, puis le chef le
produit et le sert, ce qui sort les denrées de l'inventaire du site. Le résident suit ses demandes. Le nom et la résidence d'un
résident sont des renseignements personnels ; les restrictions alimentaires ne doivent pas devenir un dossier nominatif d'allergies.

Trois questions : où vit le cycle de vie de la demande ; comment la production et la sortie d'inventaire passent aux modules
`production` et `inventaire` sans lire leurs tables ; comment conserver la trace des étapes.

## Options

Cycle de vie : (a) états libres en base, transitions vérifiées par les gestionnaires ; (b) **machine à états dans l'agrégat
`DemandeTraiteur`** (`SOUMISE`, `PRECISION_DEMANDEE`, `ACCEPTEE`, `REFUSEE`, `SERVIE`, `ANNULEE`), chaque transition refusée par une
exception typée (`TransitionInvalide`, 409).

Production : (i) inscrire le service au registre de `production` (clé site / jour / type de repas / recette, réécrite à chaque
saisie : un service de traiteur n'est pas un repas du cycle et y écraserait la production du repas) ; (ii) **le service est
déclaré dans `traiteur` (état `SERVIE`)**, la proposition acceptée faisant foi de ce qui est produit.

Sortie d'inventaire : (1) commande d'`inventaire` appelée par `traiteur` (dépendance d'un module vers les commandes d'un autre) ;
(2) **événement `DemandeTraiteurServie` publié par `traiteur`, consigné par un abonné d'`inventaire`** (`ConsignerTraiteurGestionnaire`),
comme la production (ADR 0131) : un mets sort les ingrédients de sa composition prévue à l'échelle des portions, une denrée sort dans
son unité, nature `SORTIE_TRAITEUR`, origine `TRAITEUR` dérivée de la demande et du rang de l'article.

Trace : (α) journal de configuration (refusé par `JournalConfigurationArchitectureTest` pour un module de résidents : il nommerait
une personne) ; (β) **journal des étapes en ajout seul** (`traiteur.etape` : état atteint, sujet, instant, message du chef), borné à
50 étapes (`JournalDemandeComplet`, 422).

Notification du résident : aucun port publié de `notification` n'adresse une personne par son sujet (il n'adresse que des
courriels) ; ajouter ce port toucherait le domaine de `notification`.

## Décision

**(b), (ii), (2), (β)**.

- La demande s'écrit sous verrou optimiste (version) ; le journal et la proposition ne reçoivent que des insertions, à identifiants
  dérivés de la demande et du rang (aucun `UPDATE` ni `DELETE` accordé au rôle applicatif sur ces tables).
- Le coût estimé est figé à l'acceptation, calculé par le port publié `cout.application.port.CoutsPublies` (coût par portion des
  mets au jour du service) ; il est partiel si un article n'est pas chiffré (une denrée, un mets sans coût) et n'est rendu qu'à qui
  détient `cout.lire` sur le site.
- Le délai minimal (72 h par défaut) est un paramètre du tenant sur la version lue ; il se mesure dans le fuseau du site.
- Portée : le résident ne lit et ne modifie que ses demandes (404 sinon) ; le chef et le gérant ne lisent, n'examinent et ne servent
  que les demandes des sites où leur permission vaut (404 sinon).
- Minimisation : le demandeur n'est conservé que par son sujet ; son nom affiché est résolu à la lecture par l'annuaire des
  auteurs, jamais stocké ni journalisé. Les restrictions sont un texte libre borné, attaché à la demande, jamais à la personne.
- Notification : reportée (point ouvert de VF-30) ; le résident suit l'état et le message du chef dans « Mes demandes ».

## Conséquences

- Positives : aucune table d'un autre module n'est lue ; le registre de `production` reste celui des repas ; la sortie d'inventaire
  est idempotente (un événement rejoué n'écrit rien) et dans la même transaction que le service ; la trace est complète et sans nom.
- Négatives : un article que l'inventaire ne tient pas (denrée retirée, unité inconvertible, mets sans composition) est laissé de
  côté sans empêcher le service ; l'écart paraît à la prochaine prise d'inventaire. Les quantités produites pour un service de
  traiteur n'apparaissent pas dans la journée de production du site.
- À suivre : port de notification d'une personne par son sujet (une story de `notification`) ; rapport des services de traiteur
  pour la facturation (`finance`).
