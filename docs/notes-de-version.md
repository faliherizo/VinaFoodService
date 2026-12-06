# Notes de version — VinaFoodService

Ce que chaque évolution apporte aux utilisateurs, en langage fonctionnel. Exigence : ENF-21 (accompagnement des changements :
notes de version en français). Le détail technique est dans les fiches des stories ([carnet](stories/README.md)) et les décisions
d'architecture ([ADR](adr/README.md)).

> **État au 6 décembre 2026.** Aucune version n'est encore en production : les évolutions ci-dessous forment la première version,
> en cours d'assurance (tir de charge, essai d'intrusion). À partir de la mise en production, chaque version publiée aura ici sa
> section datée, avec : nouveautés, changements de comportement, actions attendues des administrateurs, et correctifs.

## Comment lire une note de version

| Rubrique | Contenu |
|---|---|
| Nouveautés | Fonctions ajoutées, par profil d'utilisateur |
| Changements | Comportement modifié d'une fonction existante ; ce que l'utilisateur verra de différent |
| À faire par l'administrateur | Paramètre, rôle ou référentiel à revoir avant d'utiliser la nouveauté |
| Correctifs | Défauts corrigés, avec leur billet |

## Première version (en préparation)

### Fondations

- **Organisation multi-clients sécurisée** : chaque client (tenant) a ses données, ses utilisateurs, ses rôles et ses paramètres,
  isolés des autres. Interface en français et en anglais.
- **Référentiels du client** : types de repas et de plats, familles d'aliments, catégories et causes de pertes, seuils, etc. sont
  des listes que le client tient lui-même ; un gabarit de départ est fourni à l'inscription.
- **Sites et lieux de stockage** : régions, sites (fuseau horaire, capacité), lieux de stockage typés (sec, réfrigéré, congelé).
  Un site se modifie sans écraser le travail d'un collègue ; sa fermeture termine les affectations ouvertes.
- **Organisations partenaires** : prestataires et fournisseurs, affectations datées des prestataires aux sites. Un utilisateur
  rattaché à un prestataire ne voit que les sites que celui-ci dessert ; un fournisseur ne voit que ce qui le concerne.

### Approvisionnement et recettes

- **Catalogue des denrées** : catégories, unités et conversions, valeurs nutritives, allergènes (contient, traces), articles des
  fournisseurs.
- **Prix et contrats** : listes de prix chargées par fichier (contrôlées ligne par ligne), prix conservés sans jamais être
  écrasés, variation inhabituelle mise en quarantaine pour examen ; contrats d'approvisionnement avec prix convenus et tolérance.
  Le fournisseur charge ses propres listes ; le chef de site consulte les prix de ses sites.
- **Bottin de recettes** : mets unique, versions (brouillon, active, remplacée), ingrédients, étapes, cuisson, maintien,
  ustensiles, allergènes calculés, mise à l'échelle ; photographies et fiche imprimable.
- **Gabarits de recettes** : substituts par ingrédient ; la variante se consulte avec ses allergènes recalculés.
- **Valeur nutritive** de la recette et de sa variante, avec les arrondis d'étiquetage.
- **Coût de revient** de la recette et de la portion, au prix du fournisseur du site ; ingrédients sans prix signalés ;
  intervalles de coût par type de plat.

### Planification

- **Contingents et cédules** ; cycles de menus par site ; journées d'exception.
- **Menus du cycle** avec règles de composition (non-redondance, harmonie, équilibre des coûts, répétition, couverture des
  types) évaluées et expliquées ; cycle soumis puis approuvé ou retourné par une autre personne ; coût prévisionnel par convive.
- **Prévision des présences** (facteurs : travaux, événements) ; **popularité** des plats ; **quantités recommandées** par mets,
  avec leurs facteurs explicatifs.
- **Recommandations de menus**, réemploi des surplus proposé, optimisation des ingrédients communs.
- **Simulation de scénarios** de menus et de production.

### Opérations en cuisine

- **Commandes** : besoins calculés (menus × présences − inventaire − commandes en attente), validation, bon de commande envoyé.
- **Réception** : contrôle de la qualité et de la conformité, substitutions, retours, attestation, demande de remboursement ;
  entrée automatique en inventaire.
- **Inventaire** : mouvements, inventaire théorique, prises d'inventaire, écarts et ajustements motivés, valeur par site ;
  **lots et péremption** (premier périmé, premier sorti) ; **registre de congélation**.
- **Production, surplus et pertes** : planifié, produit, servi ; registres des surplus et des pertes.
- **Alertes** : utiliser en priorité, date limite, surplus, inventaire critique, écarts.
- **Tablette hors ligne** : la réception, l'inventaire et les registres continuent sans réseau ; synchronisation au retour du
  réseau, sans doublon, conflits présentés.
- **Transferts entre sites** et production centralisée, avec charges internes.
- **Service de traiteur** : demande du résident, examen, production, sortie d'inventaire.

### Contrôle et pilotage

- **Contrôle hebdomadaire des prix facturés** contre les prix convenus ; demandes de crédit et de charge.
- **Budgets** par site et par prestataire : révisions approuvées, engagements, comptes à payer, débours ; prévisionnel du
  prestataire.
- **Rapports de coûts** : périodes, consolidation, comparaisons entre sites et périodes, évolution et attribution des variations ;
  exports.
- **Tableaux de bord par profil** (terrain, gestion, direction), indicateurs choisis par le client.
- **Contrôles de cohérence** et détection d'anomalies de saisie ; journal des saisies consultable.

### Intégrations et administration

- **Authentification unique** par le fournisseur d'identité du client ; création et retrait des comptes automatiques (SCIM) ;
  rôles portés par les groupes ; second facteur pour l'administration.
- **Connecteur financier** : budgets, factures et paiements chargés du système comptable ; engagements et demandes de crédit
  envoyés.
- **Échanges avec les fournisseurs** : listes de prix et bons de commande par API, avis de livraison offerts à la réception.
- **Reprise des données** : gabarits, validation, lots rejouables, rapport d'erreurs.
- **Métriques de licences** historisées (sites et utilisateurs actifs).
- **Exploitation** : relève dans une seconde région canadienne, supervision et alertes, procédure des pannes S1 à S4, billetterie.
- **Documentation** : dictionnaire de données généré, registre des lieux des données, composantes tierces, politique et cadre
  de sécurité ([index](README.md)).
