# ADR 0156 — Journal des saisies opérationnelles par interception, en ajout seul, auteur réduit au rôle

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-31](../stories/VF-31.md) · **Exigence :** EF-62
- **S'appuie sur :** [ADR 0004](0004-multi-locataire-base-partagee-rls.md) (multi-tenant, RLS),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0155](0155-anomalies-de-saisie-calculees-a-la-lecture-registre-de-detecteurs.md) (détection des anomalies)

## Contexte

Le client veut la traçabilité des actions, modifications et validations (EF-62).

Le socle a déjà deux journaux :
- le journal de **configuration** (chaîné, par `@ModificationConfiguration`) ;
- le journal des **consultations sensibles**.

Les saisies opérationnelles du terrain n'étaient pas tracées : présences réelles, production et portions servies, comptes
d'inventaire. Chacune remplace la précédente, de sorte qu'une correction efface la valeur corrigée. Or ce sont ces saisies que les
analyses lisent, et dont la répétition signale une anomalie (ADR 0155).

Il faut décider :
- comment tracer sans écrire du code d'audit dans chaque module ;
- si une saisie peut exister sans sa trace ;
- ce que voit le lecteur du journal de l'auteur.

## Options

**Écriture :**
- (a) un **événement de domaine** publié par chaque module, consigné par un abonné après validation de la transaction ;
- (b) une **annotation `@SaisieTracee`** sur le gestionnaire de commande, interceptée par un aspect de l'audit qui écrit la trace
  **dans la même transaction**.

**Auteur :**
- (1) toujours nommé ;
- (2) **nommé seulement pour qui détient `audit.saisies.identifier` sur tout le tenant**, réduit sinon aux rôles qu'il porte.

## Décision

Options **(b)** et **(2)**.

- **`@SaisieTracee`**, dans `commun.application.annotation`, est posée sur trois gestionnaires. Les chemins désignent des champs
  de la commande aplatie.

  | Nature | Gestionnaire | Objet |
  |---|---|---|
  | `prevision.presence-reelle` | `EnregistrerPresenceReelleGestionnaire` | site, jour, repas |
  | `production.repas` | `EnregistrerProductionGestionnaire` | site, jour, repas |
  | `inventaire.compte` | `CompterGestionnaire` | prise, denrée |

  Tracer une autre saisie, c'est poser l'annotation : le module n'importe rien de l'audit.
- **Même transaction** : l'aspect `InterceptionSaisiesAdaptateur` exécute la saisie puis écrit sa trace dans une même
  transaction. L'échec de l'une annule l'autre : une saisie n'existe jamais sans sa trace, et une saisie refusée n'est pas
  tracée.
- **Trace en ajout seul** : table `audit.trace_saisie`.
  - Clé `(locataire_id, id)`, RLS forcée, `SELECT`/`INSERT` seulement.
  - Contenu : nature, objet (deux traces du même objet : la seconde en est la correction), site et jour concernés, valeur, contenu
    aplati borné, auteur et instant.
  - Le contenu ne garde que les valeurs saisies : ni tenant, ni auteur, ni texte libre (motif, commentaire).
  - L'auteur est désigné par son **sujet stable**, jamais par son nom.
- **Lecture** : `GET /api/v1/audit/saisies` (`audit.saisies.lire`).
  - Le journal est paginé, de la plus récente à la plus ancienne.
  - Filtres : nature, site, objet, période d'au plus 366 jours.
  - Seuls les sites de la portée sont lus (ADR 0101). Une saisie sans site n'est lue que par qui lit tout le tenant.
  - L'auteur est nommé pour qui détient `audit.saisies.identifier` sur tout le tenant. Pour les autres, il est réduit à ses rôles,
    lus en une requête par le port `RolesActeurs`.
- **Port publié** `audit.application.port.SaisiesPubliees` : les saisies d'un site sur une fenêtre, dans l'ordre chronologique, au
  plus 5 000. Il est lu par les détecteurs du pilotage et n'applique aucune portée : c'est au lecteur de vérifier la sienne.
- **Écran** : « Journal d'audit des saisies » (`/administration/saisies`), onglet de la maquette 24. On y arrive depuis une
  anomalie, avec l'adresse `?objet=`, pour voir l'historique de la donnée.

## Conséquences

**Bénéfices :**
- chaque valeur corrigée reste lisible ;
- les détecteurs disposent d'un historique fiable ;
- aucune dépendance des modules vers l'audit, au-delà d'une annotation du socle.

**Coûts :**
- une écriture de plus par saisie, dans la transaction : budget E1 inchangé, à mesurer par le plan `vf31` ;
- la rétention du journal suit celle du socle ; une durée propre aux saisies reste à fixer.

**Options écartées :**
- **(a) événement après validation** : une panne entre la validation et la consignation perd la trace, alors qu'EF-62 exige
  qu'aucune modification ne la perde.
- **(1) auteur toujours nommé** : il expose une donnée personnelle superflue à qui contrôle la cohérence et n'a besoin que du rôle.
