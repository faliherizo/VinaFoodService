# ADR 0176 — Services de traiteur servis : coût de revient lu de l'inventaire, imputation interne au budget du site

- **Statut :** Accepté (hypothèse de travail, question au client ouverte) · **Date :** 2026-12-20 · **Story :** VF-48 ·
  **Exigences :** EF-57, EF-51, EF-53, EF-54, ENF-24, ENF-35
- **Complète :** [ADR 0145](0145-service-de-traiteur-machine-a-etats-et-sortie-d-inventaire-par-evenement.md) (sortie
  d'inventaire par événement), [ADR 0135](0135-module-finance-charges-internes-et-production-centralisee.md) (charges internes),
  [ADR 0160](0160-journal-budgetaire-abonnes-apres-validation-et-previsionnel-calcule.md) (abonnés après validation),
  [ADR 0169](0169-suites-finance-unicite-en-base-pieces-jointes-reprise-des-imputations.md) (file de reprise)

## Contexte

Depuis VF-30, un service de traiteur servi sort sa proposition de l'inventaire du site (`SORTIE_TRAITEUR`, valorisée au coût moyen
pondéré). Rien ne le rattache au budget : la valeur sortie baisse l'inventaire, mais la consommation du site (EF-51, EF-53) ne la
voit pas. Le carnet inscrit une suite « facturation des services de traiteur ». L'appel n'en dit rien d'explicite : il demande
que le traitement d'une demande soit une sortie de denrées prise en compte par l'inventaire (3.2.10.4) et que les échanges entre
unités se fassent par charges internes (EF-54).

Trois questions sont à trancher : **qui paie** (le résident, ou le budget du site), **quel coût** (l'estimation à l'acceptation,
ou la valeur réellement sortie), **qui calcule** (le traiteur, ou la finance).

## Options

1. **Facturer le résident (ou son employeur)** : facture, encaissement, relance. Écarté : l'appel ne mentionne ni paiement ni
   encaissement, et ce serait conserver des renseignements de facturation de personnes que le module ne connaît que par leur
   sujet (minimisation, ADR 0171). La question est posée au client ; une facturation serait une source de plus pour la finance,
   sans toucher au chiffrage.
2. **Imputer le coût estimé figé à l'acceptation.** Écarté : il est calculé sur les coûts publiés par le module `cout` et peut être
   partiel ; il ne correspond pas à ce que l'inventaire a réellement sorti, et l'écart serait invisible.
3. **Laisser la finance calculer** en lisant l'inventaire et les paramètres du traiteur, à la réception de `DemandeTraiteurServie`.
   Écarté : la demande servie ne montrerait pas son coût sans lire la finance ; deux modules connaîtraient la règle de chiffrage.
4. **Le traiteur chiffre le service dans sa transaction et publie le coût ; la finance l'impute après validation.** Retenu.

## Décision

- **Coût de revient** = valeur des mouvements d'inventaire d'origine `TRAITEUR` de la demande (somme des valeurs des sorties,
  coût moyen pondéré déjà calculé par l'inventaire) + **forfait par personne** du type de service × personnes ; au cent
  (`HALF_UP`). Le forfait est une donnée du tenant (0 par défaut, 0 à 1 000 $).
- **Lecture** : l'inventaire implémente le port commun `SortiesTraiteurPubliees.valeur(tenant, service)` (paquet
  `commun.application.port`, comme `StocksInventaire` : déclaré dans `inventaire`, il fermerait le cycle traiteur → inventaire →
  traiteur, l'inventaire étant abonné à la demande servie). L'origine dérivée `traiteur:{demande}:{rang}` est nommée une seule
  fois (`OrigineMouvement.traiteur`), par l'abonné de VF-30 et par ce port. La lecture a
  lieu dans la transaction du service, **après** la sortie synchrone : elle voit les mouvements écrits.
- **Consignation** : `traiteur.cout_service`, en ajout seul, dont la clé est l'identifiant de la demande : **un service, une
  imputation**, garanti en base. Une référence lisible `TRAITEUR-XXXXXXXX` (8 premiers caractères de l'identifiant) relie la
  demande et l'écriture.
- **Catégorie budgétaire** du traiteur, donnée du tenant : `CONSOMMATION` (défaut : écriture `CHARGE_INTERNE`, au réalisé, comme
  une charge interne d'EF-54), `ENGAGEMENT` (écriture `ENGAGEMENT`) ou `AUCUNE` (le coût est consigné et visible, rien n'est
  imputé).
- **Imputation** : `ServiceTraiteurChiffre` est publié dans la transaction du service ; `finance.ImputationTraiteurEcouteur`
  l'impute **après validation**, dans sa propre transaction (`ImputationIsoleeAdaptateur`, ADR 0160) : source `TRAITEUR`, fait =
  demande, site de la demande, date d'effet = jour (UTC) de la déclaration du service, comme les sorties d'inventaire. Un échec
  n'annule pas le service : il entre dans la file de reprise (ADR 0169). L'unicité `(source, fait, nature, site)` rend le rejeu
  sans effet. Montants dans la devise de tenue (ADR 0172) ; attribution au prestataire par la date (ADR 0173), à la lecture.
- **Visibilité** : sur le détail d'une demande servie, la référence et la catégorie sont lues par qui lit la demande ; les
  montants, comme le coût estimé (VF-30), par qui détient `cout.lire` sur le site.
- **Paramètres** : ressource distincte `GET`/`PUT /api/v1/traiteur/parametres/imputation`, versionnée, `traiteur.parametrer`
  (fonction administrative). La route des paramètres de VF-30 remplace délai et avis en bloc : y ajouter les forfaits ferait
  qu'un client ancien les efface en silence.

## Conséquences

- La consommation du site inclut ses services de traiteur, avec une référence qui renvoie à la demande ; le chef voit ce que son
  service a coûté.
- **Si le client demande une facturation** : nouvelle source et nouvelles pièces dans `finance`, abonnées au même événement ; le
  chiffrage ne change pas.
- **Si le client veut une autre ventilation** (par catégorie de dépense) : le journal ne porte pas de catégorie de dépense ; ce
  serait une évolution du journal (ADR 0160), hors de cette story.
- Une imputation `ENGAGEMENT` reste engagée : aucune pièce ne la lève. Le tenant qui la choisit l'accepte (aide à l'écran).
- Un service servi n'est pas annulable (VF-30) : aucune contrepassation n'est prévue. Si le client l'exige, une écriture
  `AJUSTEMENT` opposée, même source, la portera.
- Les articles laissés de côté par l'inventaire (VF-30) ne sont pas valorisés ; le forfait peut couvrir cette part.
- Le module `traiteur` dépend désormais du port publié de l'inventaire (lecture), et `finance` d'un événement de `traiteur`.
