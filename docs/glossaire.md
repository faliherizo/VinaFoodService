# Glossaire — VinaFoodService

| Terme | Définition | Dans le code |
|---|---|---|
| Tenant (donneur d'ordre) | Organisation cliente qui fait nourrir des travailleurs (ex. un exploitant de grands chantiers) ; ses données sont isolées | `LocataireId` |
| Région | Regroupement de sites défini par le tenant (ex. Haute-Rive) | `Region` (`/api/v1/regions`) |
| Site | Lieu de service : camp, résidence en territoire éloigné, cafétéria, cuisine centrale | `Installation` (API `/api/v1/installations`) |
| Implantation | Situation d'un site : période d'activité, fuseau horaire, région et capacité | `Implantation` |
| Fuseau horaire | Zone IANA du site (ex. `America/Toronto`) où s'expriment heures de service et livraisons ; jamais un décalage fixe | `FuseauHoraire` |
| Capacité | Nombre de couverts servis par repas dans un site (1 à 100 000) | `Capacite` |
| Lieu de stockage | Réserve sèche, chambre froide, congélateur d'un site | `LieuStockage` (`organisation`), `inventaire` |
| Catalogue désigné | Catalogue du tenant choisi pour un usage (types de site, types de lieu de stockage…) ; le logiciel n'en connaît aucun nom (ADR 0005) | `UsageCatalogue`, `ParametresOrganisation` |
| Organisation partenaire | Organisation qui travaille pour le tenant : prestataire ou fournisseur ; sa **nature** est une valeur du domaine, pas un référentiel, car elle décide de l'accès | `OrganisationPartenaire`, `NaturePartenaire` (`/api/v1/organisations-partenaires`) |
| Prestataire | Entreprise de services alimentaires affectée à des sites ; ses chefs et gérants n'en voient que les données | `NaturePartenaire.PRESTATAIRE`, portée d'organisation (ADR 0101) |
| Fournisseur | Entreprise qui vend les denrées ; ne voit que ses articles, ses prix et ses commandes ; ne dessert aucun site | `NaturePartenaire.FOURNISSEUR`, portée d'organisation |
| Affectation | Période (début inclus, fin exclue facultative) pendant laquelle un prestataire dessert un site ; deux affectations d'un même prestataire au même site ne se chevauchent pas | `AffectationSite`, `PeriodeAffectation` |
| Appartenance (à une organisation) | Lien d'un utilisateur avec l'organisation partenaire pour laquelle il travaille ; ses permissions ne valent alors que sur les sites qu'elle dessert au jour (aucun pour un fournisseur). Sans appartenance, il relève du donneur d'ordre | `AppartenanceOrganisation`, `OrganisationPartenaireId` |
| Numéro externe | Identifiant d'une organisation partenaire dans un registre externe (ex. numéro d'entreprise), 50 caractères au plus | `NumeroExterne` |
| Contingent | Groupe de travailleurs présent sur un site selon une cédule | `Contingent` (`prevision`) |
| Effectif | Nombre de travailleurs d'un contingent (1 à 100 000) | `Effectif` |
| Cédule | Horaire d'un contingent sur un site : une rotation à partir d'une première arrivée ; une cédule plus récente la remplace | `Cedule` |
| Présence réelle | Nombre de personnes servies à un repas d'un site un jour donné, saisi par le chef ; une nouvelle saisie du même repas la corrige | `PresenceReelle` (`prevision`) |
| Prévu par les contingents | Effectif total des contingents présents sur le site ce jour-là selon leurs cédules ; point de départ de toute prévision | `ContextePrevision.prevu` |
| Facteur de prévision | Travaux (`TRAVAUX`) ou événement hors norme (`EVENEMENT`) déclaré sur un site pour une période, avec un effet en pourcentage sur la fréquentation | `FacteurPrevision`, `NatureFacteur`, `EffetPourcentage` |
| Stratégie de prévision | Règle déterministe choisie par le tenant pour prévoir la fréquentation : `contingents` (prévu tel quel) ou `correction-ecarts` (prévu corrigé du ratio réel / prévu observé) ; elle publie ses facteurs (ADR 0104) | `PolitiquePrevision`, `CodeStrategie` |
| Repli | Prévision ramenée aux contingents quand l'historique compte moins d'observations que le minimum ; la réponse le signale | `Recommandation.repli` |
| Intervalle de prévision | Fourchette minimum – maximum autour de la prévision (± un écart type des ratios observés, déplacée par les facteurs) | `Intervalle` |
| Paramètres de prévision | Réglages versionnés du tenant : stratégie, fenêtre d'historique (7 à 90 jours), minimum d'observations (1 à 60) | `ParametresPrevision`, `FenetreHistorique`, `MinimumObservations` |
| Rotation | Partie répétée d'une cédule : jours présents puis jours absents (ex. 14-7 ; 0 absent = présence continue) | `Rotation` |
| Première arrivée | Premier jour de présence d'une cédule ; aucun travailleur du contingent n'est présent avant | `Cedule.premiereArrivee` |
| Séjour | Nombre de jours présents consécutifs d'une rotation, pendant lesquels un travailleur mange au site | `Rotation.joursPresents` |
| Denrée | Ingrédient pur ou produit consommable du catalogue centralisé du tenant ; retirée, elle n'est plus proposée mais reste lisible | `Denree` (`catalogue`, `/api/v1/catalogue/denrees`) |
| Code produit (d'une denrée) | Code choisi par le tenant (ex. `PRO-0001`), unique dans le tenant, retirées comprises, conservé en majuscules | `CodeDenree` |
| Unité principale | Unité dans laquelle une denrée se compte (kg, l, unité) ; fixée à la création, car conversions et articles s'y rapportent | `Denree.Identite.unitePrincipale` |
| Conversion d'unités | « 1 unité = facteur × unité principale » propre à la denrée (ex. 1 caisse = 18 kg) ; jamais de flottant (ADR 0103) | `FacteurConversion`, `Denree.definirConversions` |
| Présence d'un allergène | « Contient » (ingrédient) ou « Peut contenir » (traces) : valeur du domaine, reprise de l'étiquetage ; l'allergène lui-même vient du catalogue désigné | `PresenceAllergene` |
| Valeurs nutritives | Quantités des nutriments du tableau de la valeur nutritive, par 100 g ou par portion déclarée, avec leur source ; un nutriment non déclaré est inconnu, jamais 0 | `ValeursNutritives`, `Nutriment` |
| Valeur quotidienne | Quantité de référence d'un nutriment selon une norme (Santé Canada) ; le pourcentage publié la nomme | `PolitiqueValeursQuotidiennes`, `PolitiqueValeursQuotidiennesSanteCanada` |
| Article fournisseur | Une denrée telle qu'un fournisseur la vend : son code produit, son format, son unité de commande et le nombre d'unités principales qu'elle contient ; un produit actif d'un fournisseur ne désigne qu'une denrée du tenant ; jamais supprimé, seulement retiré (ses prix s'y rattachent, VF-03) | `ArticleFournisseur`, `Conditionnement` (`catalogue`), `tarification` |
| Liste de prix | Prix d'un fournisseur chargés ensemble (fichier CSV `code_produit;prix`), qui entrent en vigueur à une date ; sa période se termine la veille de la liste suivante, non rejetée, du même fournisseur (« Remplacée »). Une suivante `EN_EXAMEN` remplace déjà (ses lignes appliquées sont en vigueur) ; une liste à la même date ne remplace pas (à date égale, le prix ajouté en dernier l'emporte). État `APPLIQUEE`, `EN_EXAMEN` (une ligne en quarantaine) ou `REJETEE` (au moins une ligne en erreur : rien n'est appliqué) (ADR 0112) | `ListePrix`, `EtatListe` (`tarification`, `/api/v1/tarification/listes-prix`) |
| Ligne de prix | Une ligne d'une liste de prix : numéro de ligne du fichier, code produit, prix saisi, article reconnu, ancien et nouveau prix, variation ; statut `APPLIQUEE`, `EN_QUARANTAINE`, `ACCEPTEE`, `REJETEE` ou `EN_ERREUR` (erreurs par colonne) | `LignePrix`, `StatutLigne`, `ErreurLigne` |
| Prix en vigueur | Prix d'un article à une date : le dernier entré en vigueur au plus tard ce jour, et à date égale le dernier ajouté ; les prix sont en ajout seul, jamais modifiés ni supprimés (ADR 0112) | `PrixEnVigueur` (port de `tarification`), table `tarification.prix` |
| Quarantaine (de prix) | Mise à l'écart d'une liste rejetée (rapport de ses lignes en erreur) ou d'une ligne dont la variation dépasse le seuil ; une ligne en quarantaine n'entre dans aucun coût tant qu'elle n'est pas acceptée (prix ajouté) ou rejetée avec un motif | `StatutLigne.EN_QUARANTAINE`, `ControleListePrix`, `ListePrix.examiner` |
| Seuil de variation | Écart maximal, en pourcentage (1 à 1 000, 25 par défaut), entre le nouveau prix et le prix en vigueur à la date de la liste au-delà duquel une ligne est mise en quarantaine ; paramètre versionné du tenant | `SeuilVariation`, `ParametresTarification`, `Variation` |
| Contrat d'approvisionnement | Entente avec un fournisseur : numéro unique dans le tenant, période du … au … inclus, sites desservis, prix convenus ; état `A_VENIR`, `EN_VIGUEUR` ou `ECHU` calculé au jour | `Contrat`, `NumeroContrat`, `EtatContrat` (`tarification`, `/api/v1/tarification/contrats`) |
| Prix convenu | Prix d'un article du fournisseur fixé par un contrat d'approvisionnement, une fois par article ; référence du contrôle des prix facturés (VF-21) ; en ajout seul (avenant : VF-21) | `Contrat.PrixConvenu` |
| Périmètre de la tarification | Ce qu'un utilisateur lit de la tarification : tout le tenant ; le fournisseur auquel il est rattaché (ses listes de prix, qu'il charge lui-même) ; ou ses sites (listes et contrats des fournisseurs sous contrat non échu sur l'un d'eux). Aucun ⇒ 403 (ADR 0139) | `PerimetreTarification`, `VisibiliteTarification` |
| Fournisseur rattaché | Fournisseur auquel appartient un utilisateur (organisation partenaire de nature fournisseur), lu en base à chaque requête, jamais du jeton | `PermissionsEffectivesVue.fournisseur`, `PorteeUtilisateur.fournisseurRattache()` |
| Tolérance | Écart admis, en pourcentage (0 à 100, 2 décimales), entre un prix facturé et le prix convenu avant que le contrôle des factures ne le signale (VF-21) | `Tolerance` |
| Mets | Plat offert ; une seule recette par mets dans le tenant, le nom comparé sans égard à la casse ni aux espaces répétés, et une seule version active à la fois (EF-01) | `Recette`, `NomMets` (`recette`, `/api/v1/recette/recettes`) |
| Recette standardisée | Fiche d'un mets (nom, type de plat) et ses versions : ingrédients, étapes, cuisson, maintien de la qualité, allergènes calculés, portions, rendement, ustensiles ; photos : VF-04b | `Recette`, `VersionRecette` (`recette`) |
| Version de recette | Contenu daté d'une recette, numéroté ; état `BROUILLON` (seul modifiable, un seul à la fois), `ACTIVE` (une seule, immuable) ou `REMPLACEE` (immuable, toujours lisible). Modifier une recette active, c'est ouvrir un brouillon copié de l'active, qui la remplace à son activation (ADR 0113) | `VersionRecette`, `EtatVersion` |
| État de la recette | `BROUILLON` (aucune version active), `ACTIVE` (une version active, sans brouillon) ou `PROPOSEE` (une version active et un brouillon en attente d'approbation) ; déduit des versions | `EtatRecette` |
| Proposer / approuver (une recette) | Proposer : ouvrir et rédiger un brouillon (`recette.proposer`, chef de cuisine). Approuver : activer le brouillon, pour tous les sites (`recette.approuver`, exige une portée sur tout le tenant) | `PermissionRecette`, `PorteeRecette` |
| Allergène calculé | Allergène d'une version de recette déduit de ses denrées (catalogue, EF-29) et jamais saisi : « contient » l'emporte sur « traces » ; nomme les denrées qui le portent | `CalculAllergenes`, `AllergeneCalcule` |
| Portions de base / portion servie | Nombre de portions que donne la recette telle qu'écrite (1 à 10 000) ; quantité servie à chaque convive, dans une unité du catalogue désigné | `Portions`, `Portionnement` |
| Mise à l'échelle | Lecture d'une version pour un nombre de portions à produire : facteur = portions demandées / portions de base, appliqué à chaque ingrédient, converti dans l'unité principale de la denrée ; 1 à 100 000 portions (EF-05) | `MiseALEchelle`, `EchelleVue` |
| Ustensile de service | Ustensile (louche, cuillère à portion…) tiré du catalogue désigné, qui sert la portion ; au plus 10 par version (EF-06) | `UstensileService` |
| Gabarit de recette / composante substituable | Recette dont une composante (protéine, légume) se remplace sans créer de recette : la denrée prévue déclare au plus 10 substituts de sa catégorie, chacun avec sa quantité (ADR 0115) | `recette` |
| Variante (d'un gabarit) | Lecture d'un gabarit où des composantes sont remplacées par leurs substituts ; quantités et allergènes suivent la variante, rien n'est enregistré | `recette` |
| Gabarit de référentiels | Ensemble versionné de types de référentiels et de leurs valeurs initiales, donné à un tenant à son inscription, qu'il modifie ensuite (ADR 0106) | `referentiel` |
| Rendement | Part utilisable d'une recette, en pourcentage : (1 − perte à la préparation) × (1 − perte à la cuisson) ; pertes de 0 à 95 % | `Pertes`, `Perte` (`recette`) |
| Coût de revient | Coût d'une recette ou d'une portion selon les prix des fournisseurs qui desservent le site à la date, calculé à la lecture (ADR 0116) ; un seul arrondi au cent | `cout` (`CalculCoutRecette`, `/api/v1/couts/recettes`) |
| Offre retenue | Pour un ingrédient, l'article actif ayant un prix en vigueur le moins cher par unité principale (prix ÷ facteur de conditionnement) chez les fournisseurs du site ; à égalité, le plus petit identifiant de fournisseur puis d'article | `PolitiqueOffreLaMoinsChere` |
| Coût partiel | Coût d'une recette dont au moins un ingrédient n'a pas de prix au site ou d'unité convertible : c'est un minimum, jamais un ingrédient compté à 0 $, et il n'entre dans aucun intervalle | `CoutRecette.estPartiel`, `CauseSansCout` |
| Intervalle de coût | Classement « moins cher / neutre / plus cher » du coût par portion d'un plat, selon les bornes que le tenant fixe par type de plat ; les bornes elles-mêmes sont neutres | `IntervalleCout`, `BornesIntervalle` (`/api/v1/couts/intervalles`) |
| Cycle de menus | Suite de jours de menus d'un site, calée sur les cédules, puis répétée | `CycleMenus` (`menu`) |
| Calage | Règle qui veut qu'un cycle dure au moins le plus long séjour des cédules en vigueur sur le site à son premier jour (EF-17) | `PolitiqueCalage` |
| Durée proposée | Durée de cycle recommandée par la stratégie de calage, publiée avec ses facteurs (ADR 0104) | `Calage.dureeProposee` |
| Journée d'exception | Journée thématique convenue d'un site (bar à pâtes, pizza-poutine), placée sur un jour du cycle | `CycleMenus.exceptions` |
| Journée thématique | Valeur du catalogue que le tenant désigne pour le rôle `menu.journees-thematiques` | `JourneeThematiqueId` |
| Règle de composition | Stratégie codée et paramétrée par le tenant : non-redondance, harmonie, équilibre de coût, répétition, couverture | `menu` |
| Popularité relative | Part attendue d'un choix de plat selon les autres choix, le contingent, la saison et le site | `prevision` |
| Recommandation expliquée | Proposition (quantité, menu, réemploi) accompagnée de ses facteurs | ADR 0104 |
| Inventaire théorique | Stock calculé : prises d'inventaire + entrées − sorties estimées par les recettes produites | `inventaire` |
| Prise d'inventaire | Comptage physique périodique d'un site ; l'écart corrige le théorique | `inventaire` |
| Surplus | Production non servie, réemployable ou congelée | `production` |
| Perte | Denrée ou production jetée, valorisée, avec sa catégorie et sa cause | `production` |
| Transaction intersites | Transfert de denrées ou production centralisée, imputée au site bénéficiaire | `finance` |
| Tablette hors ligne | Client PWA qui saisit sans réseau et synchronise par commandes idempotentes | ADR 0102 |
| SCIM (provisionnement) | Protocole (RFC 7643, 7644) par lequel le répertoire du client (Entra ID) crée, modifie et désactive les comptes du tenant et pousse ses groupes | `/scim/v2/**`, `ScimUtilisateursController`, `ScimGroupesController` (ADR 0111) |
| Jeton SCIM | Secret du tenant présenté par le client de provisionnement ; montré une seule fois à l'émission, seule son empreinte SHA-256 est conservée ; le renouveler révoque le précédent | `JetonScim`, `EmpreinteJetonScim` |
| Compte provisionné | Utilisateur créé par SCIM, rattaché à son identité externe chez le fournisseur actif du tenant ; supprimé par le répertoire, il est désactivé et non effacé | `CompteProvisionne` |
| Groupe provisionné | Groupe du répertoire du client ; l'administration y lie des rôles du tenant, et ses membres reçoivent l'union des rôles de leurs groupes (attributions d'origine `federation`) | `GroupeProvisionne`, `/api/v1/acces/groupes-provisionnes` |
| Protection de l'administration | Exigence du tenant : sans preuve de second facteur (`amr` ou `acrs` du jeton), une session perd ses permissions marquées administratives au catalogue (`ReglesAcces.permissionsAdministratives()`) et garde les autres ; une méthode à facteur unique (`pwd`, `sms`…) n'est jamais une preuve | `ProtectionAdministration`, `PreuveSecondFacteur`, `PermissionsAdministratives` |
| Licence nommée | Unité de facturation de l'offre du tenant : un utilisateur actif ; l'offre fixe les licences incluses et, au besoin, un plafond (ADR 0020) | `LicencesActives`, `PlafondLicences` |
| Utilisateur actif | Utilisateur du tenant dont le compte est actif à l'instant du relevé, quelle que soit sa source (manuelle, annuaire, SCIM) ou son organisation ; un compte désactivé ne compte plus (ADR 0114) | `LicencesActives` (`identite`) |
| Site actif | Site dont la période d'activité couvre le jour du relevé : ouvert au plus tard ce jour, non fermé ce jour (fin exclue) (ADR 0114) | `DenombrementSites` (`organisation`) |
| Relevé des licences | Instantané quotidien, en ajout seul, des utilisateurs actifs et des sites actifs d'un tenant ; un seul par jour du relevé ; jamais modifié ni supprimé, conservé au-delà de la destruction des données du tenant (ENF-16, ADR 0114) | `ReleveLicences`, `/api/v1/licences/releves` |
| Jour du relevé | Date civile du tenant, dans son fuseau horaire, à l'instant où le relevé est pris : la période de mesure des licences | `ReleveLicences.jour()` |
